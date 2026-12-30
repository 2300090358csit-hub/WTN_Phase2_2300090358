package com.rentwheels.booking.controller;

import com.rentwheels.booking.dto.ApiResponse;
import com.rentwheels.booking.dto.ApiResponse.PageResponse;
import com.rentwheels.booking.dto.BookingDtos.*;
import com.rentwheels.booking.security.SecurityConfig.UserPrincipal;
import com.rentwheels.booking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BookingController {

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping("/pricing/estimate")
    public ResponseEntity<ApiResponse<PriceBreakdownDto>> estimate(@Valid @RequestBody PriceEstimateRequest req) {
        return ResponseEntity.ok(ApiResponse.ok(service.estimatePrice(req)));
    }

    @GetMapping("/bookings/available-vehicles")
    public ResponseEntity<ApiResponse<List<Long>>> bookedVehicleIds(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime pickupDateTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime returnDateTime) {
        return ResponseEntity.ok(ApiResponse.ok(service.getBookedVehicleIds(pickupDateTime, returnDateTime)));
    }

    @PostMapping("/bookings")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> create(
            @Valid @RequestBody CreateBookingRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Booking created", service.createBooking(req, principal)));
    }

    @GetMapping("/bookings/me")
    public ResponseEntity<ApiResponse<PageResponse<BookingDto>>> myBookings(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(service.myBookings(principal.userId(), PageRequest.of(page, Math.min(size, 100)))));
    }

    @GetMapping("/bookings")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<BookingDto>>> allBookings(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(service.allBookings(status, PageRequest.of(page, Math.min(size, 100)))));
    }

    @GetMapping("/bookings/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> stats() {
        return ResponseEntity.ok(ApiResponse.ok(service.getBookingStats()));
    }

    @GetMapping("/bookings/staff/assigned")
    @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<BookingDto>>> assigned(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(service.assignedToStaff(principal.userId(), PageRequest.of(page, Math.min(size, 100)))));
    }

    @GetMapping("/bookings/staff/today")
    @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, List<BookingDto>>>> today() {
        return ResponseEntity.ok(ApiResponse.ok(service.todayOperations()));
    }

    @GetMapping("/bookings/{id}")
    public ResponseEntity<ApiResponse<BookingDto>> getOne(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(service.getBooking(id, principal)));
    }

    @PostMapping("/bookings/{id}/cancel")
    public ResponseEntity<ApiResponse<BookingDto>> cancel(
            @PathVariable Long id,
            @RequestBody(required = false) CancelBookingRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("Booking cancelled", service.cancelBooking(id, req, principal)));
    }

    @PatchMapping("/bookings/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> approve(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok("Booking approved", service.transitionStatus(id, "PICKUP_READY", "Approved by admin", actor)));
    }

    @PatchMapping("/bookings/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> reject(
            @PathVariable Long id,
            @RequestBody(required = false) CancelBookingRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok("Booking rejected",
                service.transitionStatus(id, "REJECTED", req != null ? req.reason() : "Rejected by admin", actor)));
    }

    @PatchMapping("/bookings/{id}/assign-staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> assignStaff(
            @PathVariable Long id,
            @Valid @RequestBody AssignStaffRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok("Staff assigned", service.assignStaff(id, req.staffId(), actor)));
    }

    @PatchMapping("/bookings/{id}/status")
    @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody StatusTransitionRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok("Status updated", service.transitionStatus(id, req.status(), req.reason(), actor)));
    }

    @PatchMapping("/bookings/{id}/charges")
    @PreAuthorize("hasAnyRole('STAFF','ADMIN')")
    public ResponseEntity<ApiResponse<BookingDto>> charges(
            @PathVariable Long id,
            @RequestBody ApplyChargesRequest req,
            @AuthenticationPrincipal UserPrincipal actor) {
        return ResponseEntity.ok(ApiResponse.ok("Extra charges applied", service.applyExtraCharges(id, req, actor)));
    }

    @GetMapping("/coupons")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<CouponDto>>> coupons() {
        return ResponseEntity.ok(ApiResponse.ok(service.listCoupons()));
    }

    @GetMapping("/coupons/validate/{code}")
    public ResponseEntity<ApiResponse<CouponDto>> validateCoupon(
            @PathVariable String code,
            @RequestParam(defaultValue = "1000") BigDecimal orderAmount) {
        return ResponseEntity.ok(ApiResponse.ok(service.validateCouponCode(code, orderAmount)));
    }

    @PostMapping("/coupons")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CouponDto>> createCoupon(@Valid @RequestBody CouponRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Coupon created", service.saveCoupon(null, req)));
    }

    @PutMapping("/coupons/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<CouponDto>> updateCoupon(@PathVariable Long id, @Valid @RequestBody CouponRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Coupon updated", service.saveCoupon(id, req)));
    }

    @DeleteMapping("/coupons/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteCoupon(@PathVariable Long id) {
        service.deleteCoupon(id);
        return ResponseEntity.ok(ApiResponse.ok("Coupon deleted", null));
    }

    @GetMapping("/pricing/rules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<PricingRuleDto>>> rules() {
        return ResponseEntity.ok(ApiResponse.ok(service.listRules()));
    }

    @PostMapping("/pricing/rules")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PricingRuleDto>> createRule(@Valid @RequestBody PricingRuleRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Rule created", service.saveRule(null, req)));
    }

    @PutMapping("/pricing/rules/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PricingRuleDto>> updateRule(@PathVariable Long id, @Valid @RequestBody PricingRuleRequest req) {
        return ResponseEntity.ok(ApiResponse.ok("Rule updated", service.saveRule(id, req)));
    }

    @DeleteMapping("/pricing/rules/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteRule(@PathVariable Long id) {
        service.deleteRule(id);
        return ResponseEntity.ok(ApiResponse.ok("Rule deleted", null));
    }
}
