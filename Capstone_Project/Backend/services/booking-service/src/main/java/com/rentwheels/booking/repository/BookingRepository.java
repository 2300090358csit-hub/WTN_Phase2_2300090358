package com.rentwheels.booking.repository;

import com.rentwheels.booking.entity.Booking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    Optional<Booking> findByBookingCode(String bookingCode);

    Page<Booking> findByCustomerIdOrderByCreatedAtDesc(Long customerId, Pageable pageable);

    Page<Booking> findByAssignedStaffIdOrderByPickupDateTimeAsc(Long staffId, Pageable pageable);

    Page<Booking> findByStatusOrderByCreatedAtDesc(String status, Pageable pageable);

    Page<Booking> findAllByOrderByCreatedAtDesc(Pageable pageable);

    // Half-open interval [pickup, return) conflict check
    @Query("""
            SELECT COUNT(b) FROM Booking b
            WHERE b.vehicleId = :vehicleId
              AND b.status IN :blockingStatuses
              AND b.pickupDateTime < :returnDt
              AND b.returnDateTime > :pickupDt
            """)
    long countOverlappingBookings(
            @Param("vehicleId") Long vehicleId,
            @Param("pickupDt") LocalDateTime pickupDt,
            @Param("returnDt") LocalDateTime returnDt,
            @Param("blockingStatuses") Collection<String> blockingStatuses);

    @Query("""
            SELECT DISTINCT b.vehicleId FROM Booking b
            WHERE b.status IN :blockingStatuses
              AND b.pickupDateTime < :returnDt
              AND b.returnDateTime > :pickupDt
            """)
    List<Long> findBookedVehicleIdsInWindow(
            @Param("pickupDt") LocalDateTime pickupDt,
            @Param("returnDt") LocalDateTime returnDt,
            @Param("blockingStatuses") Collection<String> blockingStatuses);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.status IN ('CONFIRMED','PICKUP_READY')
              AND b.pickupDateTime >= :startOfDay AND b.pickupDateTime < :endOfDay
            ORDER BY b.pickupDateTime ASC
            """)
    List<Booking> findPickupsForDay(@Param("startOfDay") LocalDateTime start, @Param("endOfDay") LocalDateTime end);

    @Query("""
            SELECT b FROM Booking b
            WHERE b.status = 'ACTIVE'
              AND b.returnDateTime >= :startOfDay AND b.returnDateTime < :endOfDay
            ORDER BY b.returnDateTime ASC
            """)
    List<Booking> findReturnsForDay(@Param("startOfDay") LocalDateTime start, @Param("endOfDay") LocalDateTime end);

    @Query("SELECT b FROM Booking b WHERE b.status = 'AWAITING_PAYMENT' AND b.expiresAt < :now")
    List<Booking> findExpiredUnpaid(@Param("now") LocalDateTime now);

    long countByStatus(String status);
}
