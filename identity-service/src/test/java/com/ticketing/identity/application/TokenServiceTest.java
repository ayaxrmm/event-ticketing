package com.ticketing.identity.application;

import com.ticketing.common.security.CommonSecurityConfig;
import com.ticketing.common.security.JwtProperties;
import com.ticketing.identity.domain.Role;
import com.ticketing.identity.domain.User;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The token we issue must be accepted by the decoder that every other service uses. */
class TokenServiceTest {
    static final String SECRET = "test-only-secret-not-used-anywhere-else-123456";
    final JwtProperties props = new JwtProperties(SECRET, "ticketing-identity", Duration.ofHours(1));
    final TokenService tokenService = new TokenService(props);
    final User user = new User("org@example.com", "hash", "Org", Role.ORGANIZER);

    @Test
    void issuedTokenIsValidForOtherServices() {
        Jwt jwt = new CommonSecurityConfig().jwtDecoder(props).decode(tokenService.issue(user));

        assertThat(jwt.getSubject()).isEqualTo(user.getId().toString());
        assertThat(jwt.getClaimAsStringList("roles")).isEqualTo(List.of("ORGANIZER"));
        assertThat(jwt.getExpiresAt()).isAfter(jwt.getIssuedAt());
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        var otherProps = new JwtProperties("another-secret-another-secret-another-secret", "x", Duration.ofHours(1));
        String foreignToken = new TokenService(otherProps).issue(user);

        assertThatThrownBy(() -> new CommonSecurityConfig().jwtDecoder(props).decode(foreignToken))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(SECRET.getBytes(StandardCharsets.UTF_8)));
        var claims = JwtClaimsSet.builder().subject(user.getId().toString())
                .issuedAt(Instant.now().minus(Duration.ofHours(2)))
                .expiresAt(Instant.now().minus(Duration.ofHours(1)))
                .build();
        String expired = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        assertThatThrownBy(() -> new CommonSecurityConfig().jwtDecoder(props).decode(expired))
                .isInstanceOf(JwtException.class);
    }
}
