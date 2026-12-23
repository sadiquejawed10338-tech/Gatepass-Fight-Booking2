package com.gatepass.seed;

import com.gatepass.catalog.AirportCatalog;
import com.gatepass.catalog.AirportCatalog.Airport;
import com.gatepass.entity.Flight;
import com.gatepass.rag.RagIndexer;
import com.gatepass.repository.FlightRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.TreeSet;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * On startup: if there are no upcoming flights, create a week of realistic daily schedules between
 * every pair of supported airports, then turn them into chatbot documents and embed them in the background.
 * Airlines are fictional.
 */
@Component
@RequiredArgsConstructor
public class DataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    private static final String[][] AIRLINES = {{"SK", "Skyline Air"}, {"IW", "Indus Airways"}, {"MJ", "Monsoon Jet"}};
    private static final int DAYS = 7;
    private static final int DAILY_DEPARTURES = 2;
    private static final int SEATS_TOTAL = 72;

    private final FlightRepository flights;
    private final RagIndexer indexer;
    private final Clock clock;

    @Override
    public void run(ApplicationArguments args) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (flights.countByDepartureTimeAfter(now) == 0) {
            List<Flight> created = flights.saveAll(buildFlights(now));
            indexer.syncFlightsBulk(created);
            log.info("Seeded {} flights for the next {} days", created.size(), DAYS);
        }
        indexer.embedPendingAsync(); // also retries any documents that failed to embed last time
    }

    private List<Flight> buildFlights(LocalDateTime now) {
        Random random = new Random(42); // fixed seed: same schedule every fresh install
        LocalDate today = now.toLocalDate();
        List<Flight> out = new ArrayList<>();

        for (Airport from : AirportCatalog.all()) {
            for (Airport to : AirportCatalog.all()) {
                if (from.code().equals(to.code())) {
                    continue;
                }
                double km = AirportCatalog.distanceKm(from, to);
                int minutes = (int) Math.round(km / 760.0 * 60) + 40;
                long baseFare = Math.round((1800 + km * 3.3) / 50.0) * 50;

                Set<Integer> hours = new TreeSet<>();
                while (hours.size() < DAILY_DEPARTURES) {
                    hours.add(6 + random.nextInt(16)); // departures between 06:xx and 21:xx
                }
                for (int hour : hours) {
                    String[] airline = AIRLINES[random.nextInt(AIRLINES.length)];
                    String flightNo = airline[0] + "-" + (100 + random.nextInt(900));
                    int minute = random.nextInt(4) * 15;

                    for (int day = 0; day < DAYS; day++) {
                        LocalDateTime departure = today.plusDays(day).atTime(hour, minute);
                        if (!departure.isAfter(now.plusMinutes(30))) {
                            continue;
                        }
                        Flight f = new Flight();
                        f.setFlightNo(flightNo);
                        f.setAirline(airline[1]);
                        f.setOrigin(from.code());
                        f.setDestination(to.code());
                        f.setDepartureTime(departure);
                        f.setArrivalTime(departure.plusMinutes(minutes));
                        f.setFare(BigDecimal.valueOf(Math.round(baseFare * (0.9 + random.nextDouble() * 0.3) / 10.0) * 10)
                                .setScale(2));
                        f.setSeatsTotal(SEATS_TOTAL);
                        f.setSeatsAvailable(12 + random.nextInt(SEATS_TOTAL - 11)); // 12..72
                        out.add(f);
                    }
                }
            }
        }
        return out;
    }
}
