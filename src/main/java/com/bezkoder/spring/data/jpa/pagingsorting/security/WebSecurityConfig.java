package com.bezkoder.spring.data.jpa.pagingsorting.security;

import java.net.URI;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.oauth2.client.registration.*;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.NullSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {
    @Bean
    public ClientRegistrationRepository registrations(
            @Value("${app.google.client-id}") String id, @Value("${app.google.client-secret}") String secret,
            @Value("${app.public-url}") URI origin, @Value("${server.servlet.session.cookie.secure}") boolean secure) {
        boolean local = "localhost".equals(origin.getHost()) || "127.0.0.1".equals(origin.getHost());
        if (id.isBlank() || secret.isBlank()) throw new IllegalStateException("Missing Google configuration");
        if (origin.getHost() == null || origin.getUserInfo() != null || !origin.getPath().isEmpty()
                || origin.getQuery() != null || origin.getFragment() != null
                || !("https".equals(origin.getScheme()) && secure || local && "http".equals(origin.getScheme()))) {
            throw new IllegalStateException("Expected HTTPS origin and secure cookie outside loopback");
        }
        var google = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                .clientId(id).clientSecret(secret).scope("openid", "email", "profile")
                .tokenUri("https://oauth2.googleapis.com/token")
                .issuerUri("https://accounts.google.com")
                .redirectUri(origin + "/login/oauth2/code/google").build();
        return new InMemoryClientRegistrationRepository(google);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, LocalAccess access) throws Exception {
        var sessions = new SessionAccess(access);
        http.requestCache(cache -> cache.disable())
                .sessionManagement(session -> session.sessionFixation(fixation -> fixation.changeSessionId()))
                .addFilterBefore(sessions, CsrfFilter.class)
                .oauth2Login(login -> login.loginPage("/login")
                        .securityContextRepository(new NullSecurityContextRepository())
                        .authorizedClientRepository(new SessionAccess.DiscardTokens())
                        .userInfoEndpoint(info -> info.oidcUserService(request ->
                                new DefaultOidcUser(java.util.List.of(), request.getIdToken())))
                        .successHandler(sessions::login)
                        .failureHandler((request, response, failure) -> {
                            OidcFailure.log(request, failure);
                            SessionAccess.reject(request, response);
                        }))
                .logout(logout -> logout.logoutUrl("/api/auth/logout")
                        .invalidateHttpSession(true).deleteCookies("JSESSIONID")
                        .logoutSuccessHandler((request, response, auth) -> {
                            if (auth != null && auth.getPrincipal() instanceof LocalAccess.Account account)
                                SessionAccess.audit.info("logout account={}", account.id());
                            response.setStatus(204);
                        }))
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, failure) -> {
                            SessionAccess.audit.info("anonymous_denied");
                            response.setStatus(401);
                        })
                        .accessDeniedHandler((request, response, failure) -> {
                            SessionAccess.audit.info("access_denied");
                            response.setStatus(403);
                        }))
                .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/oauth2/authorization/google", "/login/oauth2/code/google").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/test/all").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/test/user").hasAnyRole("USER", "MODERATOR", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/test/mod").hasRole("MODERATOR")
                .requestMatchers(HttpMethod.GET, "/api/test/admin").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/test/prensa").hasRole("PRENSA")
                .requestMatchers(HttpMethod.GET,
                        "/api/dashboard", "/api/dashboard/excel", "/api/dashboard/opciones", "/api/dashboard/expedientes",
                        "/api/infraciones", "/api/infraciones/{id:[0-9]+}",
                        "/api/entregas", "/api/entregas/{id:[0-9]+}",
                        "/api/portada/*", "/api/cedula/*", "/api/cedulatitular/*",
                        "/api/oficio/*", "/api/convenio/*", "/api/recibo/*",
                        "/api/recibocuotas/*", "/api/recibocuotas/*/*", "/api/reciboanticipo/*")
                    .hasAnyRole("ADMIN", "MODERATOR")
                .requestMatchers(HttpMethod.POST, "/api/infraciones", "/api/infraciones/*/convenio")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/infraciones/*", "/api/infraciones/*/entrega")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.DELETE, "/api/infraciones/*", "/api/infraciones/*/convenio")
                    .hasRole("ADMIN")
                // Registration, demo CRUD and unlisted operations are closed.
                .anyRequest().denyAll());

        return http.build();
    }
}
