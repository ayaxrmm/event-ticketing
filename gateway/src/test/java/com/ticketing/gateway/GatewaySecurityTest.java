package com.ticketing.gateway;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.gateway.jwt-secret=" + GatewaySecurityTest.SECRET,
                "app.gateway.allowed-origin=http://localhost:3000"})
@AutoConfigureWebTestClient
class GatewaySecurityTest {
    static final String SECRET = "test-only-secret-not-used-anywhere-else-123456";

    @Autowired
    WebTestClient client;

    @Test
    void missingTokenIs401() {
        client.get().uri("/api/v1/events").exchange().expectStatus().isUnauthorized();
    }

    @Test
    void invalidTokenIs401() {
        client.get().uri("/api/v1/events").header("Authorization", "Bearer not-a-jwt")
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void tokenSignedWithAnotherKeyIs401() {
        client.get().uri("/api/v1/events")
                .header("Authorization", "Bearer " + token("another-secret-another-secret-another-secret"))
                .exchange().expectStatus().isUnauthorized();
    }

    @Test
    void validTokenPassesTheGateway() {
        client.get().uri("/api/v1/events").header("Authorization", "Bearer " + token(SECRET))
                .exchange()

                .expectStatus().value(status -> assertThat(status).isNotIn(401, 403));
    }

    @Test
    void loginIsPublic() {
        client.post().uri("/api/v1/auth/login").exchange()
                .expectStatus().value(status -> assertThat(status).isNotEqualTo(401));
    }

    private static String token(String secret) {
        var encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secret.getBytes(StandardCharsets.UTF_8)));
        var claims = JwtClaimsSet.builder()
                .subject("11111111-1111-1111-1111-111111111111")
                .claim("roles", List.of("CUSTOMER"))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }
}
