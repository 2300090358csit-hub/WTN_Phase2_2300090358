package com.rentwheels.booking.repository;

import com.rentwheels.booking.entity.VehicleBookingLock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface VehicleLockRepository extends JpaRepository<VehicleBookingLock, Long> {
    @Modifying
    @Query(value = "INSERT IGNORE INTO vehicle_booking_locks (vehicle_id, updated_at) VALUES (:vehicleId, CURRENT_TIMESTAMP)", nativeQuery = true)
    void ensureLockRowExists(@Param("vehicleId") Long vehicleId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT l FROM VehicleBookingLock l WHERE l.vehicleId = :vehicleId")
    Optional<VehicleBookingLock> findByVehicleIdForUpdate(@Param("vehicleId") Long vehicleId);
}
