package com.rentwheels.booking.service;

import com.rentwheels.booking.client.VehicleClient.VehicleSummary;
import com.rentwheels.booking.dto.BookingDtos.PriceBreakdownDto;
import com.rentwheels.booking.entity.Coupon;
import com.rentwheels.booking.entity.PricingRule;
import com.rentwheels.booking.exception.AppException;
import com.rentwheels.booking.repository.CouponRepository;
import com.rentwheels.booking.repository.PricingRuleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PricingService {

    private final CouponRepository couponRepo;
    private final PricingRuleRepository pricingRuleRepo;
    private final BigDecimal taxRate;

    public PricingService(CouponRepository couponRepo,
                          PricingRuleRepository pricingRuleRepo,
                          @Value("${app.booking.tax-rate:0.18}") BigDecimal taxRate) {
        this.couponRepo = couponRepo;
        this.pricingRuleRepo = pricingRuleRepo;
        this.taxRate = taxRate;
    }

    public PriceBreakdownDto calculate(VehicleSummary vehicle,
                                       LocalDateTime pickup,
                                       LocalDateTime returnDt,
                                       String couponCode,
                                       boolean strictCoupon) {
        if (!returnDt.isAfter(pickup)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Return date/time must be after pickup date/time");
        }
        long minutes = Duration.between(pickup, returnDt).toMinutes();
        long durationHours = Math.max(1, (long) Math.ceil(minutes / 60.0));
        long billableDays = durationHours / 24;
        long extraHours = durationHours % 24;

        BigDecimal dayRate = vehicle.pricePerDay();
        BigDecimal hourRate = vehicle.pricePerHour();
        BigDecimal baseAmount;
        if (billableDays == 0) {
            baseAmount = hourRate.multiply(BigDecimal.valueOf(extraHours)).min(dayRate);
        } else {
            BigDecimal extraHourCost = hourRate.multiply(BigDecimal.valueOf(extraHours)).min(dayRate);
            baseAmount = dayRate.multiply(BigDecimal.valueOf(billableDays)).add(extraHourCost);
        }
        baseAmount = money(baseAmount);

        BigDecimal multiplier = resolveMultiplier(vehicle, pickup.toLocalDate(), returnDt.toLocalDate());
        BigDecimal seasonalAdjustment = money(baseAmount.multiply(multiplier.subtract(BigDecimal.ONE)));
        BigDecimal adjustedSubtotal = money(baseAmount.add(seasonalAdjustment));

        BigDecimal discount = BigDecimal.ZERO;
        String appliedCode = null;
        if (couponCode != null && !couponCode.isBlank()) {
            Coupon c = validateCouponInternal(couponCode.trim(), adjustedSubtotal, strictCoupon);
            if (c != null) {
                discount = computeDiscount(c, adjustedSubtotal);
                appliedCode = c.getCode();
            }
        }

        BigDecimal taxableAmount = money(adjustedSubtotal.subtract(discount).max(BigDecimal.ZERO));
        BigDecimal taxAmount = money(taxableAmount.multiply(taxRate));
        BigDecimal deposit = money(vehicle.securityDeposit() != null ? vehicle.securityDeposit() : BigDecimal.ZERO);
        BigDecimal totalAmount = money(taxableAmount.add(taxAmount).add(deposit));

        return new PriceBreakdownDto(
                durationHours, billableDays, extraHours, baseAmount,
                multiplier, seasonalAdjustment, appliedCode, discount,
                taxableAmount, taxRate, taxAmount, deposit, totalAmount
        );
    }

    public Coupon validateCoupon(String code, BigDecimal orderAmount) {
        return validateCouponInternal(code, orderAmount, true);
    }

    public BigDecimal computeCancellationFee(BigDecimal totalAmount, BigDecimal securityDeposit, LocalDateTime pickupDt) {
        BigDecimal rentalPortion = totalAmount.subtract(securityDeposit).max(BigDecimal.ZERO);
        long hoursUntilPickup = Duration.between(LocalDateTime.now(), pickupDt).toHours();
        if (hoursUntilPickup >= 48) return BigDecimal.ZERO;
        if (hoursUntilPickup >= 24) return money(rentalPortion.multiply(new BigDecimal("0.10")));
        return money(rentalPortion.multiply(new BigDecimal("0.25")));
    }

    private BigDecimal resolveMultiplier(VehicleSummary vehicle, LocalDate start, LocalDate end) {
        List<PricingRule> rules = pricingRuleRepo.findByActiveTrue();
        BigDecimal best = BigDecimal.ONE;
        boolean touchesWeekend = touchesWeekend(start, end);
        Long categoryId = vehicle.category() != null ? vehicle.category().id() : null;

        for (PricingRule r : rules) {
            boolean dateMatch = !start.isAfter(r.getEndDate()) && !end.isBefore(r.getStartDate());
            boolean catMatch = r.getCategoryId() == null || r.getCategoryId().equals(categoryId);
            boolean wkMatch = !r.isWeekendOnly() || touchesWeekend;
            if (dateMatch && catMatch && wkMatch && r.getMultiplier().compareTo(best) > 0) {
                best = r.getMultiplier();
            }
        }
        return best;
    }

    private boolean touchesWeekend(LocalDate start, LocalDate end) {
        LocalDate cur = start;
        for (int i = 0; i < 14 && !cur.isAfter(end); i++, cur = cur.plusDays(1)) {
            DayOfWeek d = cur.getDayOfWeek();
            if (d == DayOfWeek.SATURDAY || d == DayOfWeek.SUNDAY) return true;
        }
        return false;
    }

    private Coupon validateCouponInternal(String code, BigDecimal subtotal, boolean strict) {
        var opt = couponRepo.findByCodeIgnoreCase(code);
        if (opt.isEmpty()) {
            if (strict) throw new AppException(HttpStatus.BAD_REQUEST, "Coupon code not found");
            return null;
        }
        Coupon c = opt.get();
        LocalDateTime now = LocalDateTime.now();
        if (!c.isActive() || now.isBefore(c.getValidFrom()) || now.isAfter(c.getValidTo())) {
            if (strict) throw new AppException(HttpStatus.BAD_REQUEST, "Coupon is inactive or expired");
            return null;
        }
        if (c.getUsedCount() >= c.getUsageLimit()) {
            if (strict) throw new AppException(HttpStatus.BAD_REQUEST, "Coupon usage limit reached");
            return null;
        }
        if (subtotal.compareTo(c.getMinOrderAmount()) < 0) {
            if (strict) throw new AppException(HttpStatus.BAD_REQUEST,
                    "Minimum order amount for " + c.getCode() + " is ₹" + c.getMinOrderAmount());
            return null;
        }
        return c;
    }

    public BigDecimal computeDiscount(Coupon c, BigDecimal subtotal) {
        BigDecimal d;
        if ("PERCENTAGE".equalsIgnoreCase(c.getDiscountType())) {
            d = subtotal.multiply(c.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        } else {
            d = c.getDiscountValue();
        }
        if (c.getMaxDiscountAmount() != null && d.compareTo(c.getMaxDiscountAmount()) > 0) {
            d = c.getMaxDiscountAmount();
        }
        return money(d.min(subtotal));
    }

    public static BigDecimal money(BigDecimal val) {
        return val.setScale(2, RoundingMode.HALF_UP);
    }
}
