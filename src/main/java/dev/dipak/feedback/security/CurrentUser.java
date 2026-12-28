package dev.dipak.feedback.security;

import dev.dipak.feedback.domain.Role;
import org.springframework.security.oauth2.jwt.Jwt;

/** The caller, taken from the verified JWT. The business id always comes from here, never from a request body. */
public record CurrentUser(String username, Role role, long businessId) {
    public static CurrentUser from(Jwt jwt) {
        return new CurrentUser(jwt.getSubject(), Role.valueOf(jwt.getClaimAsString("role")),
                ((Number) jwt.getClaim("bid")).longValue());
    }

    public boolean isManager() { return role == Role.MANAGER; }
}
