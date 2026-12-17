package com.bezkoder.spring.data.jpa.pagingsorting.security;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthorizationException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.databind.json.JsonMapper;

final class OidcFailure {
    // The provider's error parameter, descriptions, messages and URLs are untrusted.
    private static final Set<String> CODES = Set.of(
            "access_denied", "invalid_request", "invalid_client", "invalid_grant", "invalid_scope",
            "unauthorized_client", "unsupported_grant_type", "unsupported_response_type",
            "redirect_uri_mismatch", "server_error", "temporarily_unavailable", "interaction_required",
            "login_required", "consent_required", "account_selection_required", "org_internal",
            "admin_policy_enforced", "authorization_request_not_found", "client_registration_not_found",
            "invalid_state_parameter", "invalid_redirect_uri", "invalid_token_response",
            "invalid_id_token", "missing_id_token", "invalid_nonce", "invalid_token");

    private OidcFailure() {}

    // Spring decodes OAuth errors on 400, but wraps a token endpoint 401 as a generic HTTP error.
    private static String tokenError(RestClientResponseException response) {
        byte[] body = response.getResponseBodyAsByteArray();
        if (body.length == 0 || body.length > 8192) return "none";
        try {
            String value = JsonMapper.shared().readTree(body).path("error").asString("");
            return CODES.contains(value) ? value : "other";
        } catch (RuntimeException ignored) {
            return "none";
        }
    }

    static void log(HttpServletRequest request, AuthenticationException failure) {
        String code = "none";
        String nested = "none";
        boolean jwt = false;
        int status = 0;
        Throwable root = failure;
        for (int depth = 0; root != null && depth < 12; depth++) {
            String raw = switch (root) {
                case OAuth2AuthenticationException ex -> ex.getError().getErrorCode();
                case OAuth2AuthorizationException ex -> ex.getError().getErrorCode();
                default -> null;
            };
            if (raw != null) {
                String safe = CODES.contains(raw) ? raw : "other";
                if (code.equals("none")) code = safe;
                else if (!safe.equals(code)) nested = safe;
            }
            if (root instanceof JwtException) jwt = true;
            if (root instanceof RestClientResponseException response) {
                status = response.getStatusCode().value();
                if (code.equals("invalid_token_response") && status == 401) nested = tokenError(response);
            }
            if (root.getCause() == null) break;
            root = root.getCause();
        }
        String phase = switch (code) {
            case "authorization_request_not_found", "invalid_state_parameter" -> "session_state";
            case "client_registration_not_found" -> "client";
            case "invalid_id_token", "invalid_nonce" -> "id_token";
            default -> {
                if (request.getParameter("error") != null) yield "authorization";
                if (jwt) yield "id_token";
                yield switch (code) {
                    case "invalid_token_response", "invalid_client", "invalid_grant", "missing_id_token",
                         "unauthorized_client", "unsupported_grant_type" -> "token_exchange";
                    default -> "callback";
                };
            }
        };
        SessionAccess.audit.warn("oidc_denied phase={} exception={} oauth_error={} nested_error={} "
                        + "cause={} root={} http_status={} session={} cookie={}",
                phase, failure.getClass().getSimpleName(), code, nested,
                failure.getCause() == null ? "none" : failure.getCause().getClass().getSimpleName(),
                root.getClass().getSimpleName(), status, request.getSession(false) != null,
                request.isRequestedSessionIdFromCookie());
    }
}
