package com.gatepass.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/** The number of passengers is simply the number of names. The client never sends a price or a user id. */
public record BookingRequest(
        @NotNull(message = "Choose a flight") @Positive(message = "Choose a flight") Long flightId,

        @NotEmpty(message = "Add at least one passenger")
        @Size(max = 9, message = "You can book up to 9 passengers at a time")
        List<
            @NotBlank(message = "Enter the passenger's name")
            @Size(min = 2, max = 60, message = "Name must be 2 to 60 characters")
            @Pattern(regexp = "^[\\p{L} .'-]+$", message = "Name can only contain letters, spaces, . ' and -")
            String> passengerNames) {
}
