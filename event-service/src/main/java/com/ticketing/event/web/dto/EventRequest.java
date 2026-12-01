package com.ticketing.event.web.dto;

import com.ticketing.event.domain.EventCategory;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record EventRequest(
        @Schema(example = "Imagine Dragons - Almaty") @NotBlank @Size(max = 200) String title,
        @Schema(example = "World tour 2027") @Size(max = 2000) String description,
        @Schema(example = "CONCERT") @NotNull EventCategory category,
        @Schema(example = "Almaty Arena") @NotBlank @Size(max = 200) String venue,
        @Schema(example = "Almaty") @NotBlank @Size(max = 100) String city,
        @Schema(example = "2027-06-01T15:00:00Z") @NotNull @Future Instant startsAt,
        @Schema(example = "2027-06-01T18:00:00Z") @NotNull @Future Instant endsAt) {
}
