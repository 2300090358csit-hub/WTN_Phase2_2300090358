package com.rentwheels.booking.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "vehicle_booking_locks")
public class VehicleBookingLock {
    @Id
    @Column(name = "vehicle_id")
    private Long vehicleId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public VehicleBookingLock() {}
    public VehicleBookingLock(Long vehicleId) { this.vehicleId = vehicleId; this.updatedAt = Instant.now(); }

    public Long getVehicleId() { return vehicleId; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
