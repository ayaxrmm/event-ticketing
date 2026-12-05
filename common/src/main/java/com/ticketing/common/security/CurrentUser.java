package com.ticketing.common.security;

import com.ticketing.common.error.ForbiddenException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.UUID;

/**
 * The caller, read from the validated JWT: id = "sub" claim, admin = has role ADMIN.
 * Ownership rule used in every service: the owner or an ADMIN may access a resource.
 */
public record CurrentUser(UUID id, boolean admin) {
    public static CurrentUser from(Authentication authentication) {
        UUID id = UUID.fromString(authentication.getName());
        boolean admin = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(("ROLE_" + Roles.ADMIN)::equals);
        return new CurrentUser(id, admin);
    }

    public boolean isOwnerOrAdmin(UUID ownerId) {
        return admin || id.equals(ownerId);
    }

    /** Throws 403 if the caller is neither the owner nor an ADMIN. */
    public void requireOwnerOrAdmin(UUID ownerId) {
        if (!isOwnerOrAdmin(ownerId)) {
            throw new ForbiddenException("You can access only your own resources");
        }
    }
}
