package com.ticketing.identity.web.dto;

import com.ticketing.identity.domain.Role;
import jakarta.validation.constraints.NotNull;

public record ChangeRoleRequest(@NotNull Role role) {
}
