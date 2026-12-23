package com.gatepass.dto;

import com.gatepass.entity.Booking;
import com.gatepass.entity.BookingStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public record BookingResponse(Long id, String pnr, BookingStatus status, List<String> passengerNames,
                              int passengerCount, BigDecimal totalFare, LocalDateTime createdAt,
                              LocalDateTime cancelledAt, FlightResponse flight) {

    public static BookingResponse from(Booking b) {
        return new BookingResponse(b.getId(), b.getPnr(), b.getStatus(),
                Arrays.asList(b.getPassengerNames().split("\\|")), b.getPassengerCount(),
                b.getTotalFare(), b.getCreatedAt(), b.getCancelledAt(), FlightResponse.from(b.getFlight()));
    }
}
