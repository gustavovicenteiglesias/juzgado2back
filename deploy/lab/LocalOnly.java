package com.bezkoder.spring.data.jpa.pagingsorting;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.*;
import org.springframework.security.oauth2.client.registration.*;

// Compiled only by Docker target lab-build. Not in the normal Maven source tree.
@Configuration
class LocalOnly {
    @Bean
    @Primary
    ClientRegistrationRepository simulated(@Qualifier("registrations") ClientRegistrationRepository real) {
        var google = real.findByRegistrationId("google");
        if (!"https://localhost:18443/login/oauth2/code/google".equals(google.getRedirectUri()))
            throw new IllegalStateException("Local test origin required");
        return new InMemoryClientRegistrationRepository(ClientRegistration.withClientRegistration(google)
                .authorizationUri("https://localhost:18443/mock/authorize")
                .tokenUri("http://oidc:9000/token").jwkSetUri("http://oidc:9000/keys")
                .userInfoUri("http://oidc:9000/unused").build());
    }
}
