package com.bezkoder.spring.data.jpa.pagingsorting.security;

import com.bezkoder.spring.data.jpa.pagingsorting.security.jwt.AuthEntryPointJwt;
import com.bezkoder.spring.data.jpa.pagingsorting.security.jwt.AuthTokenFilter;
import com.bezkoder.spring.data.jpa.pagingsorting.security.service.UserDetailsServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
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
@EnableGlobalMethodSecurity(
		// securedEnabled = true,
		// jsr250Enabled = true,
		prePostEnabled = true)
public class WebSecurityConfig extends WebSecurityConfigurerAdapter {
	@Autowired
	UserDetailsServiceImpl userDetailsService;

	@Autowired
	private AuthEntryPointJwt unauthorizedHandler;

	@Bean
	public AuthTokenFilter authenticationJwtTokenFilter() {
		return new AuthTokenFilter();
	}

	@Override
	public void configure(AuthenticationManagerBuilder authenticationManagerBuilder) throws Exception {
		authenticationManagerBuilder.userDetailsService(userDetailsService).passwordEncoder(passwordEncoder());
	}

	@Bean
	@Override
	public AuthenticationManager authenticationManagerBean() throws Exception {
		return super.authenticationManagerBean();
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

    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http.logout().disable().cors().and().csrf().disable()
                .exceptionHandling().authenticationEntryPoint(unauthorizedHandler).and()
                .sessionManagement().sessionCreationPolicy(SessionCreationPolicy.STATELESS).and()
                .authorizeRequests()
                .antMatchers(HttpMethod.POST, "/api/auth/signin").permitAll()
                .antMatchers(HttpMethod.GET, "/api/test/all").permitAll()
                .antMatchers(HttpMethod.GET, "/api/test/user").hasAnyRole("USER", "MODERATOR", "ADMIN")
                .antMatchers(HttpMethod.GET, "/api/test/mod").hasRole("MODERATOR")
                .antMatchers(HttpMethod.GET, "/api/test/admin").hasRole("ADMIN")
                .antMatchers(HttpMethod.GET, "/api/test/prensa").hasRole("PRENSA")
                .antMatchers(HttpMethod.GET,
                        "/api/infraciones", "/api/infraciones/{id:[0-9]+}",
                        "/api/entregas", "/api/entregas/{id:[0-9]+}",
                        "/api/portada/*", "/api/cedula/*", "/api/cedulatitular/*",
                        "/api/oficio/*", "/api/convenio/*", "/api/recibo/*",
                        "/api/recibocuotas/*", "/api/recibocuotas/*/*", "/api/reciboanticipo/*")
                    .hasAnyRole("ADMIN", "MODERATOR")
                .antMatchers(HttpMethod.POST, "/api/infraciones", "/api/infraciones/*/convenio")
                    .hasRole("ADMIN")
                .antMatchers(HttpMethod.PUT, "/api/infraciones/*", "/api/infraciones/*/entrega")
                    .hasRole("ADMIN")
                .antMatchers(HttpMethod.DELETE, "/api/infraciones/*", "/api/infraciones/*/convenio")
                    .hasRole("ADMIN")
                // Registration, demo CRUD and unlisted operations are closed.
                .anyRequest().denyAll();

        http.addFilterBefore(authenticationJwtTokenFilter(), UsernamePasswordAuthenticationFilter.class);
    }
}
