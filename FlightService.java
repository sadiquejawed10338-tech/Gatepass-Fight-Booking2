package com.gatepass.service;

import com.gatepass.catalog.AirportCatalog;
import com.gatepass.dto.AirportResponse;
import com.gatepass.dto.FlightResponse;
import com.gatepass.exception.ApiException;
import com.gatepass.repository.FlightRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FlightService {

    private final FlightRepository flights;
    private final Clock clock;

    public List<AirportResponse> airports() {
        return AirportCatalog.all().stream().map(AirportResponse::from).toList();
    }

    public List<FlightResponse> search(String from, String to, LocalDate date, int passengers) {
        String origin = from.toUpperCase(Locale.ROOT);
        String destination = to.toUpperCase(Locale.ROOT);
        if (!AirportCatalog.exists(origin) || !AirportCatalog.exists(destination)) {
            throw ApiException.badRequest("Choose airports from the list.");
        }
        if (origin.equals(destination)) {
            throw ApiException.badRequest("Departure and arrival airports must be different.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime start = date.atStartOfDay();
        if (start.isBefore(now)) {
            start = now; // never show flights that already left today
        }
        return flights.search(origin, destination, start, date.plusDays(1).atStartOfDay(), passengers)
                .stream().map(FlightResponse::from).toList();
    }

    public List<FlightResponse> upcoming(int limit) {
        return flights.findByDepartureTimeAfterOrderByDepartureTimeAsc(LocalDateTime.now(clock), PageRequest.of(0, limit))
                .stream().map(FlightResponse::from).toList();
    }

    public FlightResponse get(Long id) {
        return flights.findById(id).map(FlightResponse::from)
                .orElseThrow(() -> ApiException.notFound("Flight not found."));
    }
}
