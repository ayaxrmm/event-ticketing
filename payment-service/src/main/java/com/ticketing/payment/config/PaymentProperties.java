package com.ticketing.payment.config;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Typed settings from application.yml (prefix app.payment).
 *
 * @param provider      which PaymentProvider bean to create: "stub" or "approve-all"
 * @param declinedCards test card numbers that the stub provider always declines
 */
@Validated
@ConfigurationProperties(prefix = "app.payment")
public record PaymentProperties(
        @NotBlank String provider,
        List<String> declinedCards) {

    public PaymentProperties {
        declinedCards = declinedCards == null ? List.of() : List.copyOf(declinedCards);
    }
}
