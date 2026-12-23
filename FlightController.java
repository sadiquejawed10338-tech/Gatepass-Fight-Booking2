package com.gatepass.controller;

import com.gatepass.dto.AirportResponse;
import com.gatepass.dto.FlightResponse;
import com.gatepass.service.FlightService;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/flights")
@RequiredArgsConstructor
@Validated
public class FlightController {

    private final FlightService flights;

    @GetMapping("/airports")
    public List<AirportResponse> airports() {
        return flights.airports();
    }

    @GetMapping("/upcoming")
    public List<FlightResponse> upcoming(@RequestParam(defaultValue = "8") @Min(1) @Max(20) int limit) {
        return flights.upcoming(limit);
    }

    @GetMapping("/search")
    public List<FlightResponse> search(
            @RequestParam @Pattern(regexp = "^[A-Za-z]{3}$", message = "Use a 3-letter airport code") String from,
            @RequestParam @Pattern(regexp = "^[A-Za-z]{3}$", message = "Use a 3-letter airport code") String to,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            @FutureOrPresent(message = "Choose today or a later date") LocalDate date,
            @RequestParam(defaultValue = "1") @Min(value = 1, message = "At least 1 passenger")
            @Max(value = 9, message = "At most 9 passengers") int passengers) {
        return flights.search(from, to, date, passengers);
    }

    @GetMapping("/{id}")
    public FlightResponse get(@PathVariable Long id) {
        return flights.get(id);
    }
}
