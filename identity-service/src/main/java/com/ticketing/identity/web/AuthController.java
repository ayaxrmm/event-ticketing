package com.ticketing.identity.web;

import com.ticketing.identity.application.AuthService;
import com.ticketing.identity.application.TokenService;
import com.ticketing.identity.web.dto.LoginRequest;
import com.ticketing.identity.web.dto.RegisterRequest;
import com.ticketing.identity.web.dto.TokenResponse;
import com.ticketing.identity.web.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/** Public endpoints (no token needed): register and login. */
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;
    private final TokenService tokenService;

    public AuthController(AuthService authService, TokenService tokenService) {
        this.authService = authService;
        this.tokenService = tokenService;
    }

    @PostMapping("/register")
    public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
        var user = authService.register(request.email(), request.password(), request.fullName());
        return ResponseEntity.created(URI.create("/api/v1/users/" + user.getId())).body(UserResponse.from(user));
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        String token = authService.login(request.email(), request.password(),
                clientIp(http), http.getHeader(HttpHeaders.USER_AGENT));
        return new TokenResponse(token, "Bearer", tokenService.ttlSeconds());
    }

    /**
     * Client IP for the login history. Requests come through the gateway, which appends the real
     * client address as the LAST value of X-Forwarded-For. Earlier values are sent by the client
     * itself and can be faked, so we do not trust them. Without the header: the direct peer address.
     */
    static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            String[] parts = forwarded.split(",");
            return parts[parts.length - 1].trim();
        }
        return request.getRemoteAddr();
    }
}
