package com.bezkoder.spring.data.jpa.pagingsorting;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;
import org.springframework.security.oauth2.client.registration.*;
import com.bezkoder.spring.data.jpa.pagingsorting.security.WebSecurityConfig;

// Only the browser redirect is simulated. Spring exchanges the code and fetches JWKS over loopback.
final class MockGoogle implements AutoCloseable {
    private final HttpServer server;
    private final RSAKey key;
    private volatile String answer;

    MockGoogle() throws Exception {
        key = new RSAKeyGenerator(2048).keyID("test").generate();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                String value = switch (exchange.getRequestURI().getPath()) {
                    case "/keys" -> "{\"keys\":[" + key.toPublicJWK() + "]}";
                    case "/token" -> answer;
                    default -> "{}";
                };
                byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                int status = value.contains("invalid_client") ? 401 : value.contains("invalid_grant") ? 400 : 200;
                exchange.sendResponseHeaders(status, bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
    }

    ClientRegistrationRepository registration() {
        var google = new WebSecurityConfig().registrations("mock", UUID.randomUUID().toString(),
                URI.create("https://localhost"), true).findByRegistrationId("google");
        String origin = "http://127.0.0.1:" + server.getAddress().getPort();
        return new InMemoryClientRegistrationRepository(ClientRegistration.withClientRegistration(google)
                .authorizationUri(origin + "/authorize").tokenUri(origin + "/token")
                .userInfoUri(origin + "/userinfo").jwkSetUri(origin + "/keys").build());
    }

    void issue(String email, String sub, String nonce, String variant) throws Exception {
        if (variant.equals("token_error") || variant.equals("grant_error")) {
            answer = """
                    {"error":"%s","error_description":"sensitive-marker@example.invalid"}
                    """.formatted(variant.equals("token_error") ? "invalid_client" : "invalid_grant");
            return;
        }
        Instant now = Instant.now();
        var claims = new JWTClaimsSet.Builder()
                .issuer(variant.equals("issuer") ? "https://invalid.example" : "https://accounts.google.com")
                .audience(variant.equals("audience") ? "other" : "mock").subject(sub)
                .issueTime(Date.from(now.minusSeconds(600)))
                .expirationTime(Date.from(now.plusSeconds(variant.equals("expired") ? -300 : 300)))
                .claim("email", email).claim("email_verified", !variant.equals("unverified"))
                .claim("roles", List.of("ROLE_ADMIN"))
                .claim("nonce", variant.equals("nonce") ? "other" : nonce);
        if (!variant.equals("external")) claims.claim("hd", "example.invalid");
        var token = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(), claims.build());
        token.sign(new RSASSASigner(variant.equals("signature") ? new RSAKeyGenerator(2048).generate() : key));
        answer = """
                {"access_token":"synthetic","token_type":"Bearer","expires_in":300,"id_token":"%s"}
                """.formatted(token.serialize());
    }

    public void close() {
        server.stop(0);
    }
}
