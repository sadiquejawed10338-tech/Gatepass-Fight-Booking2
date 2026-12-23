package com.gatepass.service;

import com.gatepass.dto.BookingRequest;
import com.gatepass.dto.BookingResponse;
import com.gatepass.entity.Booking;
import com.gatepass.entity.BookingStatus;
import com.gatepass.entity.Flight;
import com.gatepass.entity.User;
import com.gatepass.exception.ApiException;
import com.gatepass.rag.RagContentChangedEvent;
import com.gatepass.rag.RagIndexer;
import com.gatepass.repository.BookingRepository;
import com.gatepass.repository.FlightRepository;
import com.gatepass.repository.UserRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BookingService {

    private static final String PNR_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // no 0/O/1/I
    private static final SecureRandom RANDOM = new SecureRandom();

    private final BookingRepository bookings;
    private final FlightRepository flights;
    private final UserRepository users;
    private final RagIndexer ragIndexer;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    /**
     * Books seats. Everything below runs in ONE database transaction: the seat count, the booking row and
     * the chatbot's knowledge are updated together or not at all.
     */
    @Transactional
    public BookingResponse book(Long userId, BookingRequest req) {
        List<String> names = req.passengerNames().stream().map(String::trim).toList();
        int count = names.size();
        LocalDateTime now = LocalDateTime.now(clock);

        // Row lock: a second request for the same flight waits here until we commit.
        Flight flight = flights.findByIdForUpdate(req.flightId())
                .orElseThrow(() -> ApiException.notFound("Flight not found."));
        if (!flight.getDepartureTime().isAfter(now)) {
            throw ApiException.badRequest("This flight has already departed.");
        }
        if (flight.getSeatsAvailable() < count) {
            throw ApiException.conflict(flight.getSeatsAvailable() == 0
                    ? "This flight is sold out."
                    : "Only " + flight.getSeatsAvailable() + " seat(s) left on this flight.");
        }
        User user = users.findById(userId).orElseThrow(() -> ApiException.unauthorized("Please sign in again."));

        flight.setSeatsAvailable(flight.getSeatsAvailable() - count);

        Booking b = new Booking();
        b.setUser(user);
        b.setFlight(flight);
        b.setPnr(newPnr());
        b.setPassengerNames(String.join("|", names));
        b.setPassengerCount(count);
        // The price is computed on the server from the database fare. The client cannot influence it.
        b.setTotalFare(flight.getFare().multiply(BigDecimal.valueOf(count)));
        b.setStatus(BookingStatus.CONFIRMED);
        b.setCreatedAt(now);
        bookings.save(b);

        ragIndexer.syncFlight(flight);   // new seat count
        ragIndexer.syncTicket(b);        // new ticket
        events.publishEvent(new RagContentChangedEvent());
        return BookingResponse.from(b);
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> mine(Long userId) {
        return bookings.findByUserIdOrderByCreatedAtDesc(userId).stream().map(BookingResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public BookingResponse getMine(Long userId, Long bookingId) {
        // "Not yours" and "does not exist" look identical (404), so ids cannot be probed.
        return bookings.findByIdAndUserId(bookingId, userId).map(BookingResponse::from)
                .orElseThrow(() -> ApiException.notFound("Ticket not found."));
    }

    @Transactional
    public BookingResponse cancel(Long userId, Long bookingId) {
        Booking b = bookings.findOwnedForUpdate(bookingId, userId)
                .orElseThrow(() -> ApiException.notFound("Ticket not found."));
        if (b.getStatus() == BookingStatus.CANCELLED) {
            throw ApiException.conflict("This ticket is already cancelled.");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (!b.getFlight().getDepartureTime().isAfter(now)) {
            throw ApiException.badRequest("This flight has already departed and can no longer be cancelled.");
        }
        Flight flight = flights.findByIdForUpdate(b.getFlight().getId()).orElseThrow();
        flight.setSeatsAvailable(Math.min(flight.getSeatsTotal(), flight.getSeatsAvailable() + b.getPassengerCount()));
        b.setStatus(BookingStatus.CANCELLED);
        b.setCancelledAt(now);

        ragIndexer.syncFlight(flight);
        ragIndexer.syncTicket(b);
        events.publishEvent(new RagContentChangedEvent());
        return BookingResponse.from(b);
    }

    private String newPnr() {
        for (int attempt = 0; attempt < 10; attempt++) {
            StringBuilder sb = new StringBuilder(6);
            for (int i = 0; i < 6; i++) {
                sb.append(PNR_ALPHABET.charAt(RANDOM.nextInt(PNR_ALPHABET.length())));
            }
            String pnr = sb.toString();
            if (!bookings.existsByPnr(pnr)) {
                return pnr;
            }
        }
        throw ApiException.upstream("Could not create a booking reference. Please try again.");
    }
}
