package tn.esprit.objetsperdus.security;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.server.ResponseStatusException;

/**
 * The identity of the caller always comes from the Keycloak token (claim "sub"),
 * never from the request body, so nobody can act in someone else's name.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static String id(Authentication auth) {
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt
                && jwt.getSubject() != null && !jwt.getSubject().isBlank()) {
            return jwt.getSubject();
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing user identity");
    }

    public static boolean isAdmin(Authentication auth) {
        return auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }
}
