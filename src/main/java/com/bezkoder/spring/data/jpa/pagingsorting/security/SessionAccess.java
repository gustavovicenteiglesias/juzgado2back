package com.bezkoder.spring.data.jpa.pagingsorting.security;

import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.web.filter.OncePerRequestFilter;

final class SessionAccess extends OncePerRequestFilter {
    static final Logger audit = LoggerFactory.getLogger("security.access");
    private final LocalAccess access;

    SessionAccess(LocalAccess access) {
        this.access = access;
    }

    void login(HttpServletRequest request, HttpServletResponse response, Authentication google) throws IOException {
        LocalAccess.Account account;
        try {
            account = access.link(((OidcUser) google.getPrincipal()).getIdToken());
        } catch (RuntimeException denied) {
            audit.warn("login_denied reason={}", denied.getClass().getSimpleName());
            reject(request, response);
            return;
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(account, null,
                account.roles().stream().map(SimpleGrantedAuthority::new).toList()));
        SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context, request, response);
        audit.info("login_success account={}", account.id());
        response.sendRedirect("/");
    }

    static void reject(HttpServletRequest request, HttpServletResponse response) throws IOException {
        invalidate(request);
        response.sendRedirect("/login?error=access");
    }

    private static void invalidate(HttpServletRequest request) {
        SecurityContextHolder.clearContext();
        var session = request.getSession(false);
        if (session != null) session.invalidate();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof LocalAccess.Account account) {
            boolean valid;
            try {
                valid = account.equals(access.current(account.id()));
            } catch (RuntimeException failure) {
                audit.warn("session_check_failed reason={}", failure.getClass().getSimpleName());
                valid = false;
            }
            if (!valid) {
                invalidate(request);
                audit.info("session_revoked account={}", account.id());
                response.setStatus(401);
                return;
            }
        }
        if (auth == null && CsrfFilter.DEFAULT_CSRF_MATCHER.matches(request)) {
            audit.info("anonymous_write_denied");
            response.setStatus(401);
            return;
        }
        chain.doFilter(request, response);
    }

    // No provider API calls after login. Discard even unsolicited refresh tokens.
    static final class DiscardTokens implements OAuth2AuthorizedClientRepository {
        public <T extends OAuth2AuthorizedClient> T loadAuthorizedClient(String id, Authentication a,
                HttpServletRequest request) { return null; }
        public void saveAuthorizedClient(OAuth2AuthorizedClient c, Authentication a,
                HttpServletRequest request, HttpServletResponse response) {}
        public void removeAuthorizedClient(String id, Authentication a,
                HttpServletRequest request, HttpServletResponse response) {}
    }
}
