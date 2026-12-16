package com.bezkoder.spring.data.jpa.pagingsorting.controller;

import com.bezkoder.spring.data.jpa.pagingsorting.security.LocalAccess.Account;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
    record SessionView(long id, String username, String email, List<String> roles, String csrfToken) {}

    @GetMapping("/api/auth/me")
    public SessionView me(@AuthenticationPrincipal Account account, CsrfToken csrf) {
        return new SessionView(account.id(), account.username(), account.email(), account.roles(), csrf.getToken());
    }
}
