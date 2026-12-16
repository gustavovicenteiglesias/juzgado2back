package com.bezkoder.spring.data.jpa.pagingsorting.security.jwt;

import java.util.Date;
import java.util.Base64;
import jakarta.annotation.PostConstruct;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import com.bezkoder.spring.data.jpa.pagingsorting.security.service.UserDetailsImpl;

import io.jsonwebtoken.*;

@Component
public class JwtUtils {
	private SecretKey key;
    private JwtParser parser;

	@Value("${bezkoder.app.jwtSecret}")
	private String jwtSecret;

	@Value("${bezkoder.app.jwtExpirationMs}")
	private int jwtExpirationMs;

    @PostConstruct
    void validateSigningKey() {
        byte[] bytes = Base64.getDecoder().decode(jwtSecret);
        if (bytes.length < 64) {
            throw new IllegalStateException("JWT_SECRET requires at least 64 random bytes encoded as Base64");
        }
        key = new SecretKeySpec(bytes, "HmacSHA512");
        parser = Jwts.parser().verifyWith(key).sig().clear().add(Jwts.SIG.HS512).and().build();
    }

	public String generateJwtToken(Authentication authentication) {

		UserDetailsImpl userPrincipal = (UserDetailsImpl) authentication.getPrincipal();

		return Jwts.builder()
				.subject(userPrincipal.getUsername())
				.issuedAt(new Date())
				.expiration(new Date((new Date()).getTime() + jwtExpirationMs))
				.signWith(key, Jwts.SIG.HS512)
				.compact();
	}

	public String getUserNameFromJwtToken(String token) {
		Claims claims = parser.parseSignedClaims(token).getPayload();
        if (claims.getExpiration() == null || claims.getSubject() == null) {
            throw new JwtException("Missing required JWT claims");
        }
        return claims.getSubject();
    }
}
