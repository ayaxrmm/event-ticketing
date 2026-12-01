package com.ticketing.event.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.events")
public record EventServiceProperties(
        @Min(1) @Max(100_000) int maxSeatsPerEvent,
        @Min(1) @Max(50) int maxSeatsPerBooking,
        @NotBlank String defaultCurrency) {
}
