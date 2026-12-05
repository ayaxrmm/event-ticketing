package com.ticketing.identity.application;

import com.ticketing.common.error.ConflictException;
import com.ticketing.identity.domain.Role;
import com.ticketing.identity.domain.User;
import com.ticketing.identity.persistence.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {
    final UserRepository users = mock(UserRepository.class);
    final PasswordEncoder encoder = new BCryptPasswordEncoder(4); // low cost = fast test
    final TokenService tokens = mock(TokenService.class);
    final AuthService service = new AuthService(users, encoder, tokens);

    @Test
    void registerCreatesCustomerWithHashedPassword() {
        when(users.save(any())).thenAnswer(inv -> inv.getArgument(0));

        User user = service.register("  Aru@Example.com ", "Passw0rd!", "Aru");

        assertThat(user.getRole()).isEqualTo(Role.CUSTOMER);
        assertThat(user.getEmail()).isEqualTo("aru@example.com");
        assertThat(user.getPasswordHash()).isNotEqualTo("Passw0rd!");
        assertThat(encoder.matches("Passw0rd!", user.getPasswordHash())).isTrue();
    }

    @Test
    void registerWithExistingEmailIsConflict() {
        when(users.existsByEmail("aru@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register("aru@example.com", "Passw0rd!", "Aru"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void loginWithCorrectPasswordReturnsToken() {
        User user = new User("aru@example.com", encoder.encode("Passw0rd!"), "Aru", Role.CUSTOMER);
        when(users.findByEmail("aru@example.com")).thenReturn(Optional.of(user));
        when(tokens.issue(user)).thenReturn("jwt");

        assertThat(service.login("aru@example.com", "Passw0rd!")).isEqualTo("jwt");
    }

    @Test
    void loginWithWrongPasswordOrUnknownEmailIsRejected() {
        User user = new User("aru@example.com", encoder.encode("Passw0rd!"), "Aru", Role.CUSTOMER);
        when(users.findByEmail("aru@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> service.login("aru@example.com", "wrong-password"))
                .isInstanceOf(BadCredentialsException.class);
        assertThatThrownBy(() -> service.login("nobody@example.com", "Passw0rd!"))
                .isInstanceOf(BadCredentialsException.class);
    }
}
