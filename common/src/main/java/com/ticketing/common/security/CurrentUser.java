package com.ticketing.common.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.UUID;

public record CurrentUser(UUID id, boolean admin) {
    public static CurrentUser from(Authentication authentication) {
        UUID id = UUID.fromString(authentication.getName());
        boolean admin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(("ROLE_" + Roles.ADMIN)::equals);
        return new CurrentUser(id, admin);
    }
}
