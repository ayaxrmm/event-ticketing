package com.ticketing.identity.web.dto;

import com.ticketing.identity.domain.Role;
import com.ticketing.identity.domain.User;

import java.time.Instant;
import java.util.UUID;

/** Never contains the password hash. */
public record UserResponse(UUID id, String email, String fullName, Role role, Instant createdAt) {
    public static UserResponse from(User u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.getCreatedAt());
    }
}
