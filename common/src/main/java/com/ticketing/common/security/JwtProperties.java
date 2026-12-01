package com.ticketing.common.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * app.jwt.* - the shared HS256 key (JWT_SECRET) is used by identity-service to SIGN tokens
 * and by every other service to VERIFY them.
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank @Size(min = 32, message = "JWT secret must be at least 32 characters") String secret,
        @DefaultValue("ticketing-identity") String issuer,
        @DefaultValue("1h") Duration accessTokenTtl) {
}
