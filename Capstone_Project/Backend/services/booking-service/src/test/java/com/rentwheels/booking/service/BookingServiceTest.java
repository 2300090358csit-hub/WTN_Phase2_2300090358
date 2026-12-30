package com.rentwheels.booking.service;

import com.rentwheels.booking.client.VehicleClient;
import com.rentwheels.booking.client.VehicleClient.CategoryRef;
import com.rentwheels.booking.client.VehicleClient.VehicleSummary;
import com.rentwheels.booking.dto.ApiResponse;
import com.rentwheels.booking.dto.BookingDtos.CreateBookingRequest;
import com.rentwheels.booking.entity.Coupon;
import com.rentwheels.booking.entity.VehicleBookingLock;
import com.rentwheels.booking.exception.AppException;
import com.rentwheels.booking.repository.*;
import com.rentwheels.booking.security.SecurityConfig.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class BookingServiceTest {

    @Test
    void pricingCalculatesDaysTaxAndCouponCorrectly() {
        CouponRepository couponRepo = mock(CouponRepository.class);
        PricingRuleRepository ruleRepo = mock(PricingRuleRepository.class);
        Coupon c = new Coupon();
        c.setCode("SAVE10");
        c.setDiscountType("PERCENTAGE");
        c.setDiscountValue(new BigDecimal("10"));
        c.setMinOrderAmount(new BigDecimal("500"));
        c.setMaxDiscountAmount(new BigDecimal("1000"));
        c.setValidFrom(LocalDateTime.now().minusDays(1));
        c.setValidTo(LocalDateTime.now().plusDays(10));
        c.setUsageLimit(100);
        c.setActive(true);
        when(couponRepo.findByCodeIgnoreCase("SAVE10")).thenReturn(Optional.of(c));
        when(ruleRepo.findByActiveTrue()).thenReturn(List.of());

        PricingService pricing = new PricingService(couponRepo, ruleRepo, new BigDecimal("0.18"));
        VehicleSummary v = new VehicleSummary(1L, "City", "Honda", "City", "KA01",
                new CategoryRef(2L, "Sedan", "sedan"), new BigDecimal("200"), new BigDecimal("2000"),
                new BigDecimal("5000"), 300, new BigDecimal("12"), "AVAILABLE");

        var res = pricing.calculate(v, LocalDateTime.of(2027, 1, 11, 10, 0),
                LocalDateTime.of(2027, 1, 13, 10, 0), "SAVE10", true);

        assertThat(res.baseAmount()).isEqualByComparingTo("4000.00");
        assertThat(res.discountAmount()).isEqualByComparingTo("400.00");
        assertThat(res.taxAmount()).isEqualByComparingTo("648.00");
        assertThat(res.totalAmount()).isEqualByComparingTo("9248.00");
    }

    @Test
    void createBookingRejectsOverlappingWindowWithConflict() {
        BookingRepository bookingRepo = mock(BookingRepository.class);
        VehicleLockRepository lockRepo = mock(VehicleLockRepository.class);
        VehicleClient vehicleClient = mock(VehicleClient.class);
        PricingService pricing = new PricingService(mock(CouponRepository.class), mock(PricingRuleRepository.class), new BigDecimal("0.18"));

        VehicleSummary v = new VehicleSummary(1L, "Swift", "Maruti", "Swift", "KA01",
                new CategoryRef(1L, "Hatchback", "hatchback"), new BigDecimal("150"), new BigDecimal("1500"),
                new BigDecimal("3000"), 250, new BigDecimal("9"), "AVAILABLE");
        when(vehicleClient.getVehicleById(1L)).thenReturn(ApiResponse.ok(v));
        when(lockRepo.findByVehicleIdForUpdate(1L)).thenReturn(Optional.of(new VehicleBookingLock(1L)));
        when(bookingRepo.countOverlappingBookings(eq(1L), any(), any(), any())).thenReturn(1L);

        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
        BookingService service = new BookingService(bookingRepo, lockRepo, mock(CouponRepository.class),
                mock(PricingRuleRepository.class), vehicleClient, pricing, kafka, 15);

        CreateBookingRequest req = new CreateBookingRequest(
                1L, 1L, 1L, LocalDateTime.now().plusDays(2), LocalDateTime.now().plusDays(4), null, null);
        UserPrincipal user = new UserPrincipal(9L, "c@example.com", "CUSTOMER", "Cust");

        assertThatThrownBy(() -> service.createBooking(req, user))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.CONFLICT);
    }
}
