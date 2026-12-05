package com.ticketing.booking.web.dto;

import jakarta.validation.constraints.*;
import java.util.HashSet;
import java.util.List;

public record CreateBookingRequest(

        @NotNull
        @Positive
        Long eventId,

        @NotEmpty
        @Size(max = 50)
        List<@NotNull @Positive Long> seatIds,

        @NotBlank
        @Size(max = 100)
        String paymentToken

) {

        @AssertTrue(message = "Seat IDs must be unique")
        public boolean isSeatIdsUnique() {
                return seatIds == null
                        || new HashSet<>(seatIds).size()
                        == seatIds.size();
        }
}