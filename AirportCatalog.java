package com.gatepass.catalog;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The airports this demo supports. Used for validation, the dropdowns and flight seeding. */
public final class AirportCatalog {

    public record Airport(String code, String city, String name, double lat, double lon) {}

    private static final List<Airport> ALL = List.of(
            new Airport("DEL", "Delhi", "Indira Gandhi International", 28.5562, 77.1000),
            new Airport("BOM", "Mumbai", "Chhatrapati Shivaji Maharaj International", 19.0896, 72.8656),
            new Airport("BLR", "Bengaluru", "Kempegowda International", 13.1986, 77.7066),
            new Airport("MAA", "Chennai", "Chennai International", 12.9941, 80.1709),
            new Airport("CCU", "Kolkata", "Netaji Subhas Chandra Bose International", 22.6547, 88.4467),
            new Airport("HYD", "Hyderabad", "Rajiv Gandhi International", 17.2403, 78.4294),
            new Airport("GOI", "Goa", "Goa International", 15.3808, 73.8314),
            new Airport("AMD", "Ahmedabad", "Sardar Vallabhbhai Patel International", 23.0772, 72.6347));

    private static final Map<String, Airport> BY_CODE = new LinkedHashMap<>();

    static {
        ALL.forEach(a -> BY_CODE.put(a.code(), a));
    }

    private AirportCatalog() {}

    public static List<Airport> all() {
        return ALL;
    }

    public static boolean exists(String code) {
        return BY_CODE.containsKey(code);
    }

    public static Optional<Airport> find(String code) {
        return Optional.ofNullable(BY_CODE.get(code));
    }

    public static String city(String code) {
        Airport a = BY_CODE.get(code);
        return a == null ? code : a.city();
    }

    /** Great-circle distance in km (haversine). */
    public static double distanceKm(Airport a, Airport b) {
        double r = 6371.0;
        double dLat = Math.toRadians(b.lat() - a.lat());
        double dLon = Math.toRadians(b.lon() - a.lon());
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(a.lat())) * Math.cos(Math.toRadians(b.lat()))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }
}
