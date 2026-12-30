package com.rentwheels.vehicle.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "vehicles")
public class Vehicle {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 140) private String name;
    @Column(nullable = false, length = 80) private String brand;
    @Column(nullable = false, length = 80) private String model;
    @Column(name = "registration_number", nullable = false, unique = true, length = 40) private String registrationNumber;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private VehicleCategory category;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @Column(name = "fuel_type", nullable = false, length = 24) private String fuelType;
    @Column(nullable = false, length = 24) private String transmission;
    @Column(name = "seating_capacity", nullable = false) private int seatingCapacity;
    @Column(name = "model_year", nullable = false) private int modelYear;
    @Column(columnDefinition = "TEXT") private String description;
    @Column(name = "price_per_hour", nullable = false, precision = 10, scale = 2) private BigDecimal pricePerHour;
    @Column(name = "price_per_day", nullable = false, precision = 10, scale = 2) private BigDecimal pricePerDay;
    @Column(name = "security_deposit", nullable = false, precision = 10, scale = 2) private BigDecimal securityDeposit = BigDecimal.ZERO;
    @Column(name = "mileage_limit_per_day", nullable = false) private int mileageLimitPerDay = 250;
    @Column(name = "extra_km_charge", nullable = false, precision = 8, scale = 2) private BigDecimal extraKmCharge = BigDecimal.valueOf(10);
    @Column(name = "odometer_km", nullable = false) private int odometerKm = 0;
    @Column(nullable = false, length = 32) private String status = "AVAILABLE";
    private boolean featured = false;

    @OneToMany(mappedBy = "vehicle", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("displayOrder ASC, id ASC")
    private List<VehicleImage> images = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    @PrePersist void onCreate() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public String getRegistrationNumber() { return registrationNumber; }
    public void setRegistrationNumber(String registrationNumber) { this.registrationNumber = registrationNumber; }
    public VehicleCategory getCategory() { return category; }
    public void setCategory(VehicleCategory category) { this.category = category; }
    public Location getLocation() { return location; }
    public void setLocation(Location location) { this.location = location; }
    public String getFuelType() { return fuelType; }
    public void setFuelType(String fuelType) { this.fuelType = fuelType; }
    public String getTransmission() { return transmission; }
    public void setTransmission(String transmission) { this.transmission = transmission; }
    public int getSeatingCapacity() { return seatingCapacity; }
    public void setSeatingCapacity(int seatingCapacity) { this.seatingCapacity = seatingCapacity; }
    public int getModelYear() { return modelYear; }
    public void setModelYear(int modelYear) { this.modelYear = modelYear; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getPricePerHour() { return pricePerHour; }
    public void setPricePerHour(BigDecimal pricePerHour) { this.pricePerHour = pricePerHour; }
    public BigDecimal getPricePerDay() { return pricePerDay; }
    public void setPricePerDay(BigDecimal pricePerDay) { this.pricePerDay = pricePerDay; }
    public BigDecimal getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(BigDecimal securityDeposit) { this.securityDeposit = securityDeposit; }
    public int getMileageLimitPerDay() { return mileageLimitPerDay; }
    public void setMileageLimitPerDay(int mileageLimitPerDay) { this.mileageLimitPerDay = mileageLimitPerDay; }
    public BigDecimal getExtraKmCharge() { return extraKmCharge; }
    public void setExtraKmCharge(BigDecimal extraKmCharge) { this.extraKmCharge = extraKmCharge; }
    public int getOdometerKm() { return odometerKm; }
    public void setOdometerKm(int odometerKm) { this.odometerKm = odometerKm; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public boolean isFeatured() { return featured; }
    public void setFeatured(boolean featured) { this.featured = featured; }
    public List<VehicleImage> getImages() { return images; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
