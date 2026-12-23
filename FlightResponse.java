package com.gatepass.dto;

import com.gatepass.catalog.AirportCatalog;
import com.gatepass.entity.Flight;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;

public record FlightResponse(Long id, String flightNo, String airline,
                             String origin, String originCity, String destination, String destinationCity,
                             LocalDateTime departureTime, LocalDateTime arrivalTime, long durationMinutes,
                             BigDecimal fare, int seatsAvailable) {

    public static FlightResponse from(Flight f) {
        return new FlightResponse(f.getId(), f.getFlightNo(), f.getAirline(),
                f.getOrigin(), AirportCatalog.city(f.getOrigin()),
                f.getDestination(), AirportCatalog.city(f.getDestination()),
                f.getDepartureTime(), f.getArrivalTime(),
                Duration.between(f.getDepartureTime(), f.getArrivalTime()).toMinutes(),
                f.getFare(), f.getSeatsAvailable());
    }
}
