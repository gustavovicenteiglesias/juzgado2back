package com.bezkoder.spring.data.jpa.pagingsorting.security;

import java.util.List;
import java.util.Locale;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.bezkoder.spring.data.jpa.pagingsorting.model.ERole;

@Service
public class LocalAccess {
    private final JdbcTemplate db;

    public LocalAccess(JdbcTemplate db) {
        this.db = db;
    }

    // Avoid loading the legacy password hash.
    public record Account(long id, String username, String email, List<String> roles, long revision) {}

    @Transactional
    public Account link(OidcIdToken token) {
        String issuer = token.getIssuer().toString();
        String subject = token.getSubject();
        String email = token.getEmail();
        if (!"https://accounts.google.com".equals(issuer) || subject == null || subject.isBlank()
                || subject.length() > 255 || email == null || email.isBlank()
                || !Boolean.TRUE.equals(token.getClaims().get("email_verified"))) {
            throw denied();
        }
        String normalized = email.toLowerCase(Locale.ROOT);
        var matches = db.query("""
                SELECT id, email, oidc_issuer, oidc_sub FROM users
                WHERE LOWER(TRIM(email)) = ? AND oidc_enabled = 1 FOR UPDATE
                """, (rs, row) -> {
            if (!normalized.equals(rs.getString("email").toLowerCase(Locale.ROOT))) throw denied();
            String linked = rs.getString("oidc_sub");
            if (linked == null) {
                String hosted = token.getClaimAsString("hd");
                if (!normalized.endsWith("@gmail.com") && (hosted == null || hosted.isBlank())) throw denied();
            } else if (!subject.equals(linked) || !issuer.equals(rs.getString("oidc_issuer"))) {
                throw denied();
            }
            return rs.getLong("id");
        }, normalized);
        if (matches.size() != 1) throw denied();
        long id = matches.getFirst();
        db.update("UPDATE users SET oidc_issuer=?, oidc_sub=? WHERE id=? AND oidc_sub IS NULL",
                issuer, subject, id);
        return current(id);
    }

    @Transactional(readOnly = true)
    public Account current(long id) {
        var rows = db.query("""
                SELECT u.username, u.email, r.name,
                  (SELECT MAX(e.id) FROM access_events e WHERE e.account_id=u.id) AS revision
                FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id
                WHERE u.id=? AND u.oidc_enabled=1 AND u.oidc_sub IS NOT NULL ORDER BY r.name
                """, (rs, row) -> new Account(id, rs.getString("username"), rs.getString("email"),
                List.of(ERole.valueOf(rs.getString("name")).name()), rs.getLong("revision")), id);
        if (rows.isEmpty()) throw denied();
        Account first = rows.getFirst();
        return new Account(id, first.username(), first.email(),
                rows.stream().flatMap(a -> a.roles().stream()).toList(), first.revision());
    }

    private static AccessDeniedException denied() {
        return new AccessDeniedException("Local access denied");
    }
}
