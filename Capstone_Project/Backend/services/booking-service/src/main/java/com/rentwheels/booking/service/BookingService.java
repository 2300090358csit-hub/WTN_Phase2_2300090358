package com.rentwheels.booking.service;

import com.rentwheels.booking.client.VehicleClient;
import com.rentwheels.booking.client.VehicleClient.VehicleSummary;
import com.rentwheels.booking.config.KafkaConfig;
import com.rentwheels.booking.dto.ApiResponse.PageResponse;
import com.rentwheels.booking.dto.BookingDtos.*;
import com.rentwheels.booking.entity.*;
import com.rentwheels.booking.exception.AppException;
import com.rentwheels.booking.repository.*;
import com.rentwheels.booking.security.SecurityConfig.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    public static final List<String> BLOCKING_STATUSES = List.of(
            "PENDING", "AWAITING_PAYMENT", "CONFIRMED", "PICKUP_READY", "ACTIVE");

    private final BookingRepository bookingRepo;
    private final VehicleLockRepository lockRepo;
    private final CouponRepository couponRepo;
    private final PricingRuleRepository ruleRepo;
    private final VehicleClient vehicleClient;
    private final PricingService pricingService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final int expiryMinutes;

    public BookingService(BookingRepository bookingRepo,
                          VehicleLockRepository lockRepo,
                          CouponRepository couponRepo,
                          PricingRuleRepository ruleRepo,
                          VehicleClient vehicleClient,
                          PricingService pricingService,
                          KafkaTemplate<String, Object> kafkaTemplate,
                          @Value("${app.booking.expiry-minutes:15}") int expiryMinutes) {
        this.bookingRepo = bookingRepo;
        this.lockRepo = lockRepo;
        this.couponRepo = couponRepo;
        this.ruleRepo = ruleRepo;
        this.vehicleClient = vehicleClient;
        this.pricingService = pricingService;
        this.kafkaTemplate = kafkaTemplate;
        this.expiryMinutes = expiryMinutes;
    }

    public PriceBreakdownDto estimatePrice(PriceEstimateRequest req) {
        VehicleSummary vehicle = fetchVehicleOrThrow(req.vehicleId());
        return pricingService.calculate(vehicle, req.pickupDateTime(), req.returnDateTime(), req.couponCode(), true);
    }

    public List<Long> getBookedVehicleIds(LocalDateTime pickup, LocalDateTime returnDt) {
        if (!returnDt.isAfter(pickup)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Return date/time must be after pickup date/time");
        }
        return bookingRepo.findBookedVehicleIdsInWindow(pickup, returnDt, BLOCKING_STATUSES);
    }

    @Transactional
    public BookingDto createBooking(CreateBookingRequest req, UserPrincipal principal) {
        if (req.pickupDateTime().isBefore(LocalDateTime.now().minusMinutes(5))) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Pickup time cannot be in the past");
        }
        if (!req.returnDateTime().isAfter(req.pickupDateTime())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Return time must be after pickup time");
        }

        VehicleSummary vehicle = fetchVehicleOrThrow(req.vehicleId());
        if ("INACTIVE".equalsIgnoreCase(vehicle.status()) || "UNDER_MAINTENANCE".equalsIgnoreCase(vehicle.status())) {
            throw new AppException(HttpStatus.CONFLICT, "Vehicle is currently unavailable for booking (" + vehicle.status() + ")");
        }

        // Per-vehicle pessimistic row lock prevents phantom duplicate bookings under concurrency.
        lockRepo.ensureLockRowExists(vehicle.id());
        lockRepo.findByVehicleIdForUpdate(vehicle.id());

        long conflicts = bookingRepo.countOverlappingBookings(
                vehicle.id(), req.pickupDateTime(), req.returnDateTime(), BLOCKING_STATUSES);
        if (conflicts > 0) {
            throw new AppException(HttpStatus.CONFLICT, "Selected vehicle is already booked for the requested time window");
        }

        PriceBreakdownDto price = pricingService.calculate(
                vehicle, req.pickupDateTime(), req.returnDateTime(), req.couponCode(), true);

        if (price.couponCode() != null) {
            couponRepo.findByCodeIgnoreCase(price.couponCode()).ifPresent(c -> {
                c.setUsedCount(c.getUsedCount() + 1);
                couponRepo.save(c);
            });
        }

        Booking b = new Booking();
        b.setBookingCode("RW-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        b.setCustomerId(principal.userId());
        b.setCustomerName(principal.fullName() != null ? principal.fullName() : principal.email());
        b.setCustomerEmail(principal.email());
        b.setVehicleId(vehicle.id());
        b.setVehicleName(vehicle.name());
        b.setVehicleRegistration(vehicle.registrationNumber());
        b.setPickupLocationId(req.pickupLocationId());
        b.setReturnLocationId(req.returnLocationId());
        b.setPickupDateTime(req.pickupDateTime());
        b.setReturnDateTime(req.returnDateTime());
        b.setStatus("AWAITING_PAYMENT");
        b.setBaseAmount(price.baseAmount());
        b.setSeasonalAdjustment(price.seasonalAdjustment());
        b.setCouponCode(price.couponCode());
        b.setDiscountAmount(price.discountAmount());
        b.setTaxAmount(price.taxAmount());
        b.setSecurityDeposit(price.securityDeposit());
        b.setTotalAmount(price.totalAmount());
        b.setFinalSettlementAmount(price.totalAmount());
        b.setNotes(req.notes());
        b.setExpiresAt(LocalDateTime.now().plusMinutes(expiryMinutes));

        addHistory(b, null, "AWAITING_PAYMENT", principal.userId(), principal.role(), "Booking created; awaiting payment");
        b = bookingRepo.save(b);

        publishEvent("booking.created", "BOOKING_CREATED", b,
                "Booking " + b.getBookingCode() + " created. Complete payment within " + expiryMinutes + " minutes.");
        return toDto(b);
    }

    public BookingDto getBooking(Long id, UserPrincipal principal) {
        Booking b = findOrThrow(id);
        if (!principal.isStaffOrAdmin() && !b.getCustomerId().equals(principal.userId())) {
            throw new AppException(HttpStatus.FORBIDDEN, "You can only view your own bookings");
        }
        return toDto(b);
    }

    public PageResponse<BookingDto> myBookings(Long customerId, Pageable pageable) {
        return PageResponse.from(bookingRepo.findByCustomerIdOrderByCreatedAtDesc(customerId, pageable).map(this::toDto));
    }

    public PageResponse<BookingDto> allBookings(String status, Pageable pageable) {
        Page<Booking> page = (status != null && !status.isBlank())
                ? bookingRepo.findByStatusOrderByCreatedAtDesc(status.toUpperCase(), pageable)
                : bookingRepo.findAllByOrderByCreatedAtDesc(pageable);
        return PageResponse.from(page.map(this::toDto));
    }

    public PageResponse<BookingDto> assignedToStaff(Long staffId, Pageable pageable) {
        return PageResponse.from(bookingRepo.findByAssignedStaffIdOrderByPickupDateTimeAsc(staffId, pageable).map(this::toDto));
    }

    public Map<String, List<BookingDto>> todayOperations() {
        LocalDateTime start = LocalDate.now().atStartOfDay();
        LocalDateTime end = start.plusDays(1);
        return Map.of(
                "pickups", bookingRepo.findPickupsForDay(start, end).stream().map(this::toDto).toList(),
                "returns", bookingRepo.findReturnsForDay(start, end).stream().map(this::toDto).toList()
        );
    }

    @Transactional
    public BookingDto cancelBooking(Long id, CancelBookingRequest req, UserPrincipal principal) {
        Booking b = findOrThrow(id);
        if (!principal.isAdmin() && !b.getCustomerId().equals(principal.userId())) {
            throw new AppException(HttpStatus.FORBIDDEN, "Not allowed to cancel this booking");
        }
        if (!List.of("PENDING", "AWAITING_PAYMENT", "CONFIRMED", "PICKUP_READY").contains(b.getStatus())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Booking cannot be cancelled in status " + b.getStatus());
        }
        BigDecimal fee = "AWAITING_PAYMENT".equals(b.getStatus())
                ? BigDecimal.ZERO
                : pricingService.computeCancellationFee(b.getTotalAmount(), b.getSecurityDeposit(), b.getPickupDateTime());
        String prev = b.getStatus();
        b.setStatus("CANCELLED");
        b.setCancellationFee(fee);
        b.setCancellationReason(req != null ? req.reason() : "Cancelled by user");
        addHistory(b, prev, "CANCELLED", principal.userId(), principal.role(), b.getCancellationReason());
        b = bookingRepo.save(b);

        publishEvent("booking.cancelled", "BOOKING_CANCELLED", b,
                "Booking " + b.getBookingCode() + " was cancelled. Cancellation fee: ₹" + fee);
        return toDto(b);
    }

    @Transactional
    public BookingDto assignStaff(Long id, Long staffId, UserPrincipal actor) {
        Booking b = findOrThrow(id);
        b.setAssignedStaffId(staffId);
        addHistory(b, b.getStatus(), b.getStatus(), actor.userId(), actor.role(), "Assigned staff #" + staffId);
        return toDto(bookingRepo.save(b));
    }

    @Transactional
    public BookingDto transitionStatus(Long id, String newStatusRaw, String reason, UserPrincipal actor) {
        Booking b = findOrThrow(id);
        String next = newStatusRaw.trim().toUpperCase();
        String prev = b.getStatus();
        b.setStatus(next);
        if ("ACTIVE".equals(next) && b.getActualPickupTime() == null) b.setActualPickupTime(LocalDateTime.now());
        if ("COMPLETED".equals(next) && b.getActualReturnTime() == null) b.setActualReturnTime(LocalDateTime.now());
        if ("REJECTED".equals(next)) b.setCancellationReason(reason);
        addHistory(b, prev, next, actor.userId(), actor.role(), reason != null ? reason : "Status changed to " + next);
        b = bookingRepo.save(b);

        publishEvent("booking.status.changed", "BOOKING_" + next, b,
                "Booking " + b.getBookingCode() + " moved from " + prev + " to " + next + ".");
        return toDto(b);
    }

    @Transactional
    public void confirmAfterPayment(Long bookingId, String paymentRef) {
        bookingRepo.findById(bookingId).ifPresent(b -> {
            if ("AWAITING_PAYMENT".equals(b.getStatus()) || "PENDING".equals(b.getStatus())) {
                String prev = b.getStatus();
                b.setStatus("CONFIRMED");
                addHistory(b, prev, "CONFIRMED", null, "SYSTEM", "Payment confirmed: " + paymentRef);
                bookingRepo.save(b);
                publishEvent("booking.confirmed", "BOOKING_CONFIRMED", b,
                        "Payment received! Booking " + b.getBookingCode() + " is confirmed.");
            }
        });
    }

    @Transactional
    public BookingDto applyExtraCharges(Long id, ApplyChargesRequest req, UserPrincipal actor) {
        Booking b = findOrThrow(id);
        if (req.lateFee() != null) b.setLateFee(PricingService.money(req.lateFee()));
        if (req.extraKmCharge() != null) b.setExtraKmCharge(PricingService.money(req.extraKmCharge()));
        if (req.fuelCharge() != null) b.setFuelCharge(PricingService.money(req.fuelCharge()));
        if (req.damageCharge() != null) b.setDamageCharge(PricingService.money(req.damageCharge()));
        BigDecimal extras = b.getLateFee().add(b.getExtraKmCharge()).add(b.getFuelCharge()).add(b.getDamageCharge());
        b.setFinalSettlementAmount(PricingService.money(b.getTotalAmount().add(extras)));
        addHistory(b, b.getStatus(), b.getStatus(), actor.userId(), actor.role(),
                "Extra return charges applied: ₹" + extras + (req.notes() != null ? " - " + req.notes() : ""));
        return toDto(bookingRepo.save(b));
    }

    @Scheduled(fixedDelay = 60_000L)
    @Transactional
    public void expireUnpaidBookings() {
        List<Booking> expired = bookingRepo.findExpiredUnpaid(LocalDateTime.now());
        for (Booking b : expired) {
            b.setStatus("EXPIRED");
            addHistory(b, "AWAITING_PAYMENT", "EXPIRED", null, "SYSTEM", "Payment window expired");
            bookingRepo.save(b);
        }
    }

    public Map<String, Object> getBookingStats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalBookings", bookingRepo.count());
        for (String s : List.of("AWAITING_PAYMENT", "CONFIRMED", "PICKUP_READY", "ACTIVE", "COMPLETED", "CANCELLED", "REJECTED", "EXPIRED")) {
            m.put(s, bookingRepo.countByStatus(s));
        }
        return m;
    }

    // Coupons
    public List<CouponDto> listCoupons() { return couponRepo.findAll().stream().map(this::toCouponDto).toList(); }

    public CouponDto validateCouponCode(String code, BigDecimal amount) {
        return toCouponDto(pricingService.validateCoupon(code, amount));
    }

    @Transactional
    public CouponDto saveCoupon(Long id, CouponRequest req) {
        Coupon c = (id != null)
                ? couponRepo.findById(id).orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Coupon not found"))
                : new Coupon();
        c.setCode(req.code().trim().toUpperCase());
        c.setDescription(req.description());
        c.setDiscountType(req.discountType().trim().toUpperCase());
        c.setDiscountValue(req.discountValue());
        c.setMinOrderAmount(req.minOrderAmount() != null ? req.minOrderAmount() : BigDecimal.ZERO);
        c.setMaxDiscountAmount(req.maxDiscountAmount());
        c.setValidFrom(req.validFrom());
        c.setValidTo(req.validTo());
        c.setUsageLimit(req.usageLimit());
        c.setActive(req.active() == null || req.active());
        return toCouponDto(couponRepo.save(c));
    }

    @Transactional
    public void deleteCoupon(Long id) { couponRepo.deleteById(id); }

    // Pricing Rules
    public List<PricingRuleDto> listRules() { return ruleRepo.findAll().stream().map(this::toRuleDto).toList(); }

    @Transactional
    public PricingRuleDto saveRule(Long id, PricingRuleRequest req) {
        PricingRule r = (id != null)
                ? ruleRepo.findById(id).orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Rule not found"))
                : new PricingRule();
        r.setName(req.name().trim());
        r.setCategoryId(req.categoryId());
        r.setStartDate(req.startDate());
        r.setEndDate(req.endDate());
        r.setMultiplier(req.multiplier());
        r.setWeekendOnly(req.weekendOnly());
        r.setActive(req.active() == null || req.active());
        return toRuleDto(ruleRepo.save(r));
    }

    @Transactional
    public void deleteRule(Long id) { ruleRepo.deleteById(id); }

    private VehicleSummary fetchVehicleOrThrow(Long vehicleId) {
        try {
            var resp = vehicleClient.getVehicleById(vehicleId);
            if (resp == null || resp.data() == null) {
                throw new AppException(HttpStatus.NOT_FOUND, "Vehicle not found");
            }
            return resp.data();
        } catch (AppException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new AppException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to retrieve vehicle details: " + ex.getMessage());
        }
    }

    private Booking findOrThrow(Long id) {
        return bookingRepo.findById(id).orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "Booking not found"));
    }

    private void addHistory(Booking b, String prev, String next, Long byId, String byRole, String reason) {
        BookingStatusHistory h = new BookingStatusHistory();
        h.setBooking(b);
        h.setPreviousStatus(prev);
        h.setNewStatus(next);
        h.setChangedById(byId);
        h.setChangedByRole(byRole);
        h.setReason(reason);
        b.getStatusHistory().add(h);
    }

    private void publishEvent(String routingKey, String eventType, Booking b, String message) {
        try {
            Map<String, Object> evt = new HashMap<>();
            evt.put("eventType", eventType);
            evt.put("userId", b.getCustomerId());
            evt.put("recipientEmail", b.getCustomerEmail());
            evt.put("bookingId", b.getId());
            evt.put("bookingCode", b.getBookingCode());
            evt.put("vehicleId", b.getVehicleId());
            evt.put("title", "Booking " + b.getBookingCode());
            evt.put("message", message);
            evt.put("referenceType", "BOOKING");
            evt.put("referenceId", String.valueOf(b.getId()));
            kafkaTemplate.send(KafkaConfig.BOOKING_EVENTS_TOPIC, String.valueOf(b.getId()), evt);
        } catch (Exception ex) {
            log.warn("Could not publish {} Kafka event: {}", routingKey, ex.getMessage());
        }
    }

    private BookingDto toDto(Booking b) {
        List<StatusHistoryDto> hist = b.getStatusHistory().stream()
                .map(h -> new StatusHistoryDto(h.getId(), h.getPreviousStatus(), h.getNewStatus(),
                        h.getChangedById(), h.getChangedByRole(), h.getReason(), h.getCreatedAt()))
                .toList();
        return new BookingDto(
                b.getId(), b.getBookingCode(), b.getCustomerId(), b.getCustomerName(), b.getCustomerEmail(),
                b.getVehicleId(), b.getVehicleName(), b.getVehicleRegistration(),
                b.getPickupLocationId(), b.getReturnLocationId(),
                b.getPickupDateTime(), b.getReturnDateTime(), b.getActualPickupTime(), b.getActualReturnTime(),
                b.getAssignedStaffId(), b.getStatus(),
                b.getBaseAmount(), b.getSeasonalAdjustment(), b.getCouponCode(),
                b.getDiscountAmount(), b.getTaxAmount(), b.getSecurityDeposit(),
                b.getLateFee(), b.getExtraKmCharge(), b.getFuelCharge(), b.getDamageCharge(),
                b.getCancellationFee(), b.getTotalAmount(), b.getFinalSettlementAmount(),
                b.getNotes(), b.getCancellationReason(), b.getExpiresAt(), hist, b.getCreatedAt(), b.getUpdatedAt()
        );
    }

    private CouponDto toCouponDto(Coupon c) {
        return new CouponDto(c.getId(), c.getCode(), c.getDescription(), c.getDiscountType(), c.getDiscountValue(),
                c.getMinOrderAmount(), c.getMaxDiscountAmount(), c.getValidFrom(), c.getValidTo(),
                c.getUsageLimit(), c.getUsedCount(), c.isActive());
    }

    private PricingRuleDto toRuleDto(PricingRule r) {
        return new PricingRuleDto(r.getId(), r.getName(), r.getCategoryId(), r.getStartDate(), r.getEndDate(),
                r.getMultiplier(), r.isWeekendOnly(), r.isActive());
    }
}
