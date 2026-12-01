package com.ticketing.event.web.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AddSeatsRequest(
        @Schema(example = "VIP") @NotBlank @Size(max = 20) String section,
        @Schema(example = "2") @Min(1) @Max(26) int rows,
        @Schema(example = "10") @Min(1) @Max(100) int seatsPerRow,
        @Schema(example = "25000.00") @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
        @Schema(example = "KZT") @Pattern(regexp = "[A-Z]{3}") String currency) {
}
