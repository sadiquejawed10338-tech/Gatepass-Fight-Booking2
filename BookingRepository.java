package com.gatepass.repository;

import com.gatepass.entity.Booking;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Every method that returns a booking takes the user id. There is deliberately NO plain findById
 * used by the API, so a user can never load someone else's ticket by guessing an id.
 */
public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<Booking> findByIdAndUserId(Long id, Long userId);

    /** Locks the booking row (and its flight) so two cancel requests cannot both release the seats. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Booking b where b.id = :id and b.user.id = :userId")
    Optional<Booking> findOwnedForUpdate(@Param("id") Long id, @Param("userId") Long userId);

    boolean existsByPnr(String pnr);
}
