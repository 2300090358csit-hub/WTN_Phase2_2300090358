package com.rentwheels.booking.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "bookings")
public class Booking {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "booking_code", nullable = false, unique = true, length = 32) private String bookingCode;
    @Column(name = "customer_id", nullable = false) private Long customerId;
    @Column(name = "customer_name", nullable = false, length = 120) private String customerName;
    @Column(name = "customer_email", nullable = false, length = 160) private String customerEmail;
    @Column(name = "vehicle_id", nullable = false) private Long vehicleId;
    @Column(name = "vehicle_name", nullable = false, length = 140) private String vehicleName;
    @Column(name = "vehicle_registration", nullable = false, length = 40) private String vehicleRegistration;
    @Column(name = "pickup_location_id", nullable = false) private Long pickupLocationId;
    @Column(name = "return_location_id", nullable = false) private Long returnLocationId;
    @Column(name = "pickup_date_time", nullable = false) private LocalDateTime pickupDateTime;
    @Column(name = "return_date_time", nullable = false) private LocalDateTime returnDateTime;
    private LocalDateTime actualPickupTime;
    private LocalDateTime actualReturnTime;
    private Long assignedStaffId;
    @Column(nullable = false, length = 32) private String status;

    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal baseAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal seasonalAdjustment = BigDecimal.ZERO;
    private String couponCode;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal discountAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal taxAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal securityDeposit = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal lateFee = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal extraKmCharge = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal fuelCharge = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal damageCharge = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal cancellationFee = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal totalAmount = BigDecimal.ZERO;
    @Column(nullable = false, precision = 10, scale = 2) private BigDecimal finalSettlementAmount = BigDecimal.ZERO;

    @Column(columnDefinition = "TEXT") private String notes;
    private String cancellationReason;
    private LocalDateTime expiresAt;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("createdAt ASC, id ASC")
    private List<BookingStatusHistory> statusHistory = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    @PrePersist void onCreate() { createdAt = updatedAt = Instant.now(); }
    @PreUpdate void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getBookingCode() { return bookingCode; }
    public void setBookingCode(String bookingCode) { this.bookingCode = bookingCode; }
    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public String getCustomerEmail() { return customerEmail; }
    public void setCustomerEmail(String customerEmail) { this.customerEmail = customerEmail; }
    public Long getVehicleId() { return vehicleId; }
    public void setVehicleId(Long vehicleId) { this.vehicleId = vehicleId; }
    public String getVehicleName() { return vehicleName; }
    public void setVehicleName(String vehicleName) { this.vehicleName = vehicleName; }
    public String getVehicleRegistration() { return vehicleRegistration; }
    public void setVehicleRegistration(String vehicleRegistration) { this.vehicleRegistration = vehicleRegistration; }
    public Long getPickupLocationId() { return pickupLocationId; }
    public void setPickupLocationId(Long pickupLocationId) { this.pickupLocationId = pickupLocationId; }
    public Long getReturnLocationId() { return returnLocationId; }
    public void setReturnLocationId(Long returnLocationId) { this.returnLocationId = returnLocationId; }
    public LocalDateTime getPickupDateTime() { return pickupDateTime; }
    public void setPickupDateTime(LocalDateTime pickupDateTime) { this.pickupDateTime = pickupDateTime; }
    public LocalDateTime getReturnDateTime() { return returnDateTime; }
    public void setReturnDateTime(LocalDateTime returnDateTime) { this.returnDateTime = returnDateTime; }
    public LocalDateTime getActualPickupTime() { return actualPickupTime; }
    public void setActualPickupTime(LocalDateTime actualPickupTime) { this.actualPickupTime = actualPickupTime; }
    public LocalDateTime getActualReturnTime() { return actualReturnTime; }
    public void setActualReturnTime(LocalDateTime actualReturnTime) { this.actualReturnTime = actualReturnTime; }
    public Long getAssignedStaffId() { return assignedStaffId; }
    public void setAssignedStaffId(Long assignedStaffId) { this.assignedStaffId = assignedStaffId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public void setBaseAmount(BigDecimal baseAmount) { this.baseAmount = baseAmount; }
    public BigDecimal getSeasonalAdjustment() { return seasonalAdjustment; }
    public void setSeasonalAdjustment(BigDecimal seasonalAdjustment) { this.seasonalAdjustment = seasonalAdjustment; }
    public String getCouponCode() { return couponCode; }
    public void setCouponCode(String couponCode) { this.couponCode = couponCode; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(BigDecimal discountAmount) { this.discountAmount = discountAmount; }
    public BigDecimal getTaxAmount() { return taxAmount; }
    public void setTaxAmount(BigDecimal taxAmount) { this.taxAmount = taxAmount; }
    public BigDecimal getSecurityDeposit() { return securityDeposit; }
    public void setSecurityDeposit(BigDecimal securityDeposit) { this.securityDeposit = securityDeposit; }
    public BigDecimal getLateFee() { return lateFee; }
    public void setLateFee(BigDecimal lateFee) { this.lateFee = lateFee; }
    public BigDecimal getExtraKmCharge() { return extraKmCharge; }
    public void setExtraKmCharge(BigDecimal extraKmCharge) { this.extraKmCharge = extraKmCharge; }
    public BigDecimal getFuelCharge() { return fuelCharge; }
    public void setFuelCharge(BigDecimal fuelCharge) { this.fuelCharge = fuelCharge; }
    public BigDecimal getDamageCharge() { return damageCharge; }
    public void setDamageCharge(BigDecimal damageCharge) { this.damageCharge = damageCharge; }
    public BigDecimal getCancellationFee() { return cancellationFee; }
    public void setCancellationFee(BigDecimal cancellationFee) { this.cancellationFee = cancellationFee; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
    public BigDecimal getFinalSettlementAmount() { return finalSettlementAmount; }
    public void setFinalSettlementAmount(BigDecimal finalSettlementAmount) { this.finalSettlementAmount = finalSettlementAmount; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getCancellationReason() { return cancellationReason; }
    public void setCancellationReason(String cancellationReason) { this.cancellationReason = cancellationReason; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }
    public List<BookingStatusHistory> getStatusHistory() { return statusHistory; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
