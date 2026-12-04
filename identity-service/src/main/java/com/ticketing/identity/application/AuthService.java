package com.ticketing.identity.application;

import com.ticketing.common.error.ConflictException;
import com.ticketing.identity.domain.LoginHistory;
import com.ticketing.identity.domain.Role;
import com.ticketing.identity.domain.User;
import com.ticketing.identity.persistence.LoginHistoryRepository;
import com.ticketing.identity.persistence.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final LoginHistoryRepository loginHistory;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokenService,
                       LoginHistoryRepository loginHistory) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.loginHistory = loginHistory;
    }

    /** Self-registration always creates a CUSTOMER. Only an ADMIN can give a higher role. */
    @Transactional
    public User register(String email, String rawPassword, String fullName) {
        String normalized = normalize(email);
        if (users.existsByEmail(normalized)) {
            throw new ConflictException("Email is already registered");
        }
        User user = new User(normalized, passwordEncoder.encode(rawPassword), fullName.trim(), Role.CUSTOMER);
        return users.save(user);
    }

    /**
     * Same message for "no such user" and "wrong password", so emails cannot be guessed.
     * Only a successful login is saved to the login history.
     */
    @Transactional
    public String login(String email, String rawPassword, String ipAddress, String userAgent) {
        User user = users.findByEmail(normalize(email))
                .filter(u -> passwordEncoder.matches(rawPassword, u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        loginHistory.save(new LoginHistory(user, ipAddress, userAgent));
        return tokenService.issue(user);
    }

    private static String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
