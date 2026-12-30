package com.rentwheels.maintenance.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "inspections")
public class Inspection {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "booking_id", nullable = false) private Long bookingId;
    @Column(name = "vehicle_id", nullable = false) private Long vehicleId;
    @Column(name = "inspection_type", nullable = false, length = 24) private String inspectionType;
    @Column(name = "inspector_id", nullable = false) private Long inspectorId;
    private String inspectorName;
    @Column(name = "odometer_reading", nullable = false) private int odometerReading;
    @Column(name = "fuel_level_percent", nullable = false) private int fuelLevelPercent;
    private String exteriorCondition = "GOOD";
    private String interiorCondition = "GOOD";
    private boolean hasDamage = false;
    @Column(columnDefinition = "TEXT") private String damageDescription;
    @Column(precision = 10, scale = 2) private BigDecimal estimatedDamageCost = BigDecimal.ZERO;
    private int extraKmCount = 0;
    @Column(columnDefinition = "TEXT") private String notes;
    private Instant inspectedAt;
    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;

    @PrePersist void onCreate() { createdAt = Instant.now(); if (inspectedAt == null) inspectedAt = createdAt; }

    public Long getId() { return id; }
    public Long getBookingId() { return bookingId; }
    public void setBookingId(Long bookingId) { this.bookingId = bookingId; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public String getInspectionType() { return inspectionType; }
    public void setInspectionType(String inspectionType) { this.inspectionType = inspectionType; }
    public Long getInspectorId() { return inspectorId; }
    public void setInspectorId(Long inspectorId) { this.inspectorId = inspectorId; }
    public String getInspectorName() { return inspectorName; }
    public void setInspectorName(String inspectorName) { this.inspectorName = inspectorName; }
    public int getOdometerReading() { return odometerReading; }
    public void setOdometerReading(int odometerReading) { this.odometerReading = odometerReading; }
    public int getFuelLevelPercent() { return fuelLevelPercent; }
    public void setFuelLevelPercent(int fuelLevelPercent) { this.fuelLevelPercent = fuelLevelPercent; }
    public String getExteriorCondition() { return exteriorCondition; }
    public void setExteriorCondition(String exteriorCondition) { this.exteriorCondition = exteriorCondition; }
    public String getInteriorCondition() { return interiorCondition; }
    public void setInteriorCondition(String interiorCondition) { this.interiorCondition = interiorCondition; }
    public boolean isHasDamage() { return hasDamage; }
    public void setHasDamage(boolean hasDamage) { this.hasDamage = hasDamage; }
    public String getDamageDescription() { return damageDescription; }
    public void setDamageDescription(String damageDescription) { this.damageDescription = damageDescription; }
    public BigDecimal getEstimatedDamageCost() { return estimatedDamageCost; }
    public void setEstimatedDamageCost(BigDecimal estimatedDamageCost) { this.estimatedDamageCost = estimatedDamageCost; }
    public int getExtraKmCount() { return extraKmCount; }
    public void setExtraKmCount(int extraKmCount) { this.extraKmCount = extraKmCount; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getInspectedAt() { return inspectedAt; }
}
