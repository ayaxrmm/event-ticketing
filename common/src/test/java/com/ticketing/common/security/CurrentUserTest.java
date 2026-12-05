package com.ticketing.common.security;

import com.ticketing.common.error.ForbiddenException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CurrentUserTest {
    final UUID owner = UUID.randomUUID();

    @Test
    void ownerIsAllowed() {
        assertThatCode(() -> new CurrentUser(owner, false).requireOwnerOrAdmin(owner)).doesNotThrowAnyException();
    }

    @Test
    void adminIsAllowed() {
        assertThatCode(() -> new CurrentUser(UUID.randomUUID(), true).requireOwnerOrAdmin(owner))
                .doesNotThrowAnyException();
    }

    @Test
    void someoneElseIsForbidden() {
        assertThatThrownBy(() -> new CurrentUser(UUID.randomUUID(), false).requireOwnerOrAdmin(owner))
                .isInstanceOf(ForbiddenException.class);
    }
}
