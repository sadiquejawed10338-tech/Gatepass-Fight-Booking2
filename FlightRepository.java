package com.gatepass.repository;

import com.gatepass.entity.Flight;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FlightRepository extends JpaRepository<Flight, Long> {

    @Query("""
            select f from Flight f
            where f.origin = :origin and f.destination = :destination
              and f.departureTime >= :start and f.departureTime < :end
              and f.seatsAvailable >= :passengers
            order by f.departureTime""")
    List<Flight> search(@Param("origin") String origin, @Param("destination") String destination,
                        @Param("start") LocalDateTime start, @Param("end") LocalDateTime end,
                        @Param("passengers") int passengers);

    /** SELECT ... FOR UPDATE. Two people can never book the same last seats at the same time. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from Flight f where f.id = :id")
    Optional<Flight> findByIdForUpdate(@Param("id") Long id);

    List<Flight> findByDepartureTimeAfterOrderByDepartureTimeAsc(LocalDateTime after, Pageable pageable);

    long countByDepartureTimeAfter(LocalDateTime after);
}
