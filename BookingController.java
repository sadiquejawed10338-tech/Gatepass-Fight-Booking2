package com.gatepass.controller;

import com.gatepass.dto.BookingRequest;
import com.gatepass.dto.BookingResponse;
import com.gatepass.security.CurrentUser;
import com.gatepass.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Every handler passes CurrentUser.id() (from the JWT) down to the service. The URL never names the owner. */
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookings;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@Valid @RequestBody BookingRequest req) {
        return bookings.book(CurrentUser.id(), req);
    }

    @GetMapping
    public List<BookingResponse> mine() {
        return bookings.mine(CurrentUser.id());
    }

    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id) {
        return bookings.getMine(CurrentUser.id(), id);
    }

    @DeleteMapping("/{id}")
    public BookingResponse cancel(@PathVariable Long id) {
        return bookings.cancel(CurrentUser.id(), id);
    }
}
