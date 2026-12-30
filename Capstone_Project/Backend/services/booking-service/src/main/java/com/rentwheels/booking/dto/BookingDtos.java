package com.rentwheels.booking.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class BookingDtos {
    private BookingDtos() {}

    public record PriceEstimateRequest(
            @NotNull Long vehicleId,
            @NotNull LocalDateTime pickupDateTime,
            @NotNull LocalDateTime returnDateTime,
            String couponCode
    ) {}

    public record PriceBreakdownDto(
            long durationHours,
            long billableDays,
            long billableExtraHours,
            BigDecimal baseAmount,
            BigDecimal seasonalMultiplier,
            BigDecimal seasonalAdjustment,
            String couponCode,
            BigDecimal discountAmount,
            BigDecimal taxableAmount,
            BigDecimal taxRate,
            BigDecimal taxAmount,
            BigDecimal securityDeposit,
            BigDecimal totalAmount
    ) {}

    public record CreateBookingRequest(
            @NotNull Long vehicleId,
            @NotNull Long pickupLocationId,
            @NotNull Long returnLocationId,
            @NotNull LocalDateTime pickupDateTime,
            @NotNull LocalDateTime returnDateTime,
            String couponCode,
            String notes
    ) {}

    public record StatusHistoryDto(
            Long id, String previousStatus, String newStatus,
            Long changedById, String changedByRole, String reason, Instant createdAt
    ) {}

    public record BookingDto(
            Long id, String bookingCode, Long customerId, String customerName, String customerEmail,
            Long vehicleId, String vehicleName, String vehicleRegistration,
            Long pickupLocationId, Long returnLocationId,
            LocalDateTime pickupDateTime, LocalDateTime returnDateTime,
            LocalDateTime actualPickupTime, LocalDateTime actualReturnTime,
            Long assignedStaffId, String status,
            BigDecimal baseAmount, BigDecimal seasonalAdjustment, String couponCode,
            BigDecimal discountAmount, BigDecimal taxAmount, BigDecimal securityDeposit,
            BigDecimal lateFee, BigDecimal extraKmCharge, BigDecimal fuelCharge,
            BigDecimal damageCharge, BigDecimal cancellationFee,
            BigDecimal totalAmount, BigDecimal finalSettlementAmount,
            String notes, String cancellationReason, LocalDateTime expiresAt,
            List<StatusHistoryDto> statusHistory, Instant createdAt, Instant updatedAt
    ) {}

    public record CancelBookingRequest(String reason) {}
    public record StatusTransitionRequest(@NotBlank String status, String reason) {}
    public record AssignStaffRequest(@NotNull Long staffId) {}
    public record ApplyChargesRequest(
            BigDecimal lateFee, BigDecimal extraKmCharge, BigDecimal fuelCharge,
            BigDecimal damageCharge, String notes) {}

    public record CouponRequest(
            @NotBlank String code, String description, @NotBlank String discountType,
            @NotNull @DecimalMin("0.01") BigDecimal discountValue,
            @DecimalMin("0.00") BigDecimal minOrderAmount,
            BigDecimal maxDiscountAmount,
            @NotNull LocalDateTime validFrom, @NotNull LocalDateTime validTo,
            @Min(1) int usageLimit, Boolean active) {}

    public record CouponDto(
            Long id, String code, String description, String discountType, BigDecimal discountValue,
            BigDecimal minOrderAmount, BigDecimal maxDiscountAmount,
            LocalDateTime validFrom, LocalDateTime validTo, int usageLimit, int usedCount, boolean active) {}

    public record PricingRuleRequest(
            @NotBlank String name, Long categoryId, @NotNull LocalDate startDate, @NotNull LocalDate endDate,
            @NotNull @DecimalMin("0.50") @DecimalMax("3.00") BigDecimal multiplier,
            boolean weekendOnly, Boolean active) {}

    public record PricingRuleDto(
            Long id, String name, Long categoryId, LocalDate startDate, LocalDate endDate,
            BigDecimal multiplier, boolean weekendOnly, boolean active) {}
}
