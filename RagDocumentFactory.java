package com.gatepass.rag;

import com.gatepass.catalog.AirportCatalog;
import com.gatepass.entity.Booking;
import com.gatepass.entity.BookingStatus;
import com.gatepass.entity.Flight;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Locale;

/**
 * Step 1 of RAG ("indexing"): turns database rows into plain sentences. These sentences are what gets
 * embedded, retrieved and finally shown to the language model, so they spell out every fact explicitly.
 */
public final class RagDocumentFactory {

    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("EEEE, d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private RagDocumentFactory() {}

    public static String flightTitle(Flight f) {
        return "Flight " + f.getFlightNo() + " " + f.getOrigin() + " to " + f.getDestination()
                + ", " + f.getDepartureTime().format(SHORT_DATE);
    }

    public static String flightText(Flight f) {
        Duration d = Duration.between(f.getDepartureTime(), f.getArrivalTime());
        String arrivalDay = f.getArrivalTime().toLocalDate().equals(f.getDepartureTime().toLocalDate())
                ? "" : " (next day)";
        return "Flight " + f.getFlightNo() + " (" + f.getAirline() + ") from " + place(f.getOrigin())
                + " to " + place(f.getDestination()) + ". Departs " + f.getDepartureTime().format(LONG_DATE)
                + " (" + f.getDepartureTime().toLocalDate() + ") at " + f.getDepartureTime().format(TIME)
                + " IST, arrives " + f.getArrivalTime().format(TIME) + " IST" + arrivalDay
                + ". Duration " + (d.toMinutes() / 60) + "h " + (d.toMinutes() % 60) + "m. Fare INR "
                + f.getFare().stripTrailingZeros().toPlainString() + " per passenger. Seats available: "
                + f.getSeatsAvailable() + " of " + f.getSeatsTotal() + ".";
    }

    public static String ticketTitle(Booking b) {
        return "Ticket " + b.getPnr() + " (" + b.getFlight().getFlightNo() + ", " + b.getStatus() + ")";
    }

    public static String ticketText(Booking b) {
        Flight f = b.getFlight();
        String names = String.join(", ", Arrays.asList(b.getPassengerNames().split("\\|")));
        String status = b.getStatus() == BookingStatus.CANCELLED
                ? "CANCELLED on " + b.getCancelledAt().format(LONG_DATE) + " (seats were released)"
                : "CONFIRMED";
        return "Ticket with booking reference (PNR) " + b.getPnr() + ", status " + status + ". Flight "
                + f.getFlightNo() + " (" + f.getAirline() + ") from " + place(f.getOrigin()) + " to "
                + place(f.getDestination()) + ", departs " + f.getDepartureTime().format(LONG_DATE) + " ("
                + f.getDepartureTime().toLocalDate() + ") at " + f.getDepartureTime().format(TIME)
                + " IST, arrives " + f.getArrivalTime().format(TIME) + " IST. Passengers (" + b.getPassengerCount()
                + "): " + names + ". Total fare INR " + b.getTotalFare().stripTrailingZeros().toPlainString()
                + ". Booked on " + b.getCreatedAt().format(LONG_DATE) + ".";
    }

    private static String place(String code) {
        return AirportCatalog.city(code) + " (" + code + ")";
    }
}
