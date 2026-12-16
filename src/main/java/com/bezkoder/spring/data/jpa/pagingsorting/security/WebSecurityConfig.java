package com.bezkoder.spring.data.jpa.pagingsorting.security;

import com.bezkoder.spring.data.jpa.pagingsorting.security.jwt.AuthEntryPointJwt;
import com.bezkoder.spring.data.jpa.pagingsorting.security.jwt.AuthTokenFilter;
import com.bezkoder.spring.data.jpa.pagingsorting.security.service.UserDetailsServiceImpl;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.HttpMethod;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import java.util.Arrays;



@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class WebSecurityConfig {
    @Bean
    public AuthTokenFilter authenticationJwtTokenFilter() {
        return new AuthTokenFilter();
    }

    @Bean
    public AuthenticationManager authenticationManager(UserDetailsServiceImpl users, PasswordEncoder encoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList(
                "http://localhost:5173",
                "http://localhost:3000",
                "https://juzgado2.areco.gob.ar",
                "https://apijuzgado2.areco.ar",
                "https://test.juzgado2.areco.ar",
                "https://www.test.juzgado2.areco.ar"

        ));
        configuration.setAllowedMethods(Arrays.asList(
                "GET", "POST", "PUT", "DELETE", "OPTIONS"
        ));
        configuration.setAllowedHeaders(Arrays.asList("*"));
        configuration.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, AuthEntryPointJwt unauthorizedHandler,
                                                   AuthTokenFilter jwtFilter) throws Exception {
        http.logout(logout -> logout.disable())
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                // Bearer only. Re-enable CSRF before introducing cookie-based sessions.
                .csrf(csrf -> csrf.disable())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorizedHandler))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                // Allow only internal error dispatch so a 400/404 is not rewritten as 401/403.
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/signin").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/test/all").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/test/user").hasAnyRole("USER", "MODERATOR", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/test/mod").hasRole("MODERATOR")
                .requestMatchers(HttpMethod.GET, "/api/test/admin").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/test/prensa").hasRole("PRENSA")
                .requestMatchers(HttpMethod.GET,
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

        return http.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class).build();
    }
}
