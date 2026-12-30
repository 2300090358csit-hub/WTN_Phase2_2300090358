package com.rentwheels.payment.service;

import com.rentwheels.payment.client.BookingClient;
import com.rentwheels.payment.client.BookingClient.BookingSummary;
import com.rentwheels.payment.config.KafkaConfig;
import com.rentwheels.payment.dto.ApiResponse.*;
import com.rentwheels.payment.entity.Invoice;
import com.rentwheels.payment.entity.Payment;
import com.rentwheels.payment.entity.Refund;
import com.rentwheels.payment.repository.InvoiceRepository;
import com.rentwheels.payment.repository.PaymentRepository;
import com.rentwheels.payment.repository.RefundRepository;
import com.rentwheels.payment.security.SecurityConfig.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepo;
    private final RefundRepository refundRepo;
    private final InvoiceRepository invoiceRepo;
    private final BookingClient bookingClient;
    private final InvoicePdfService pdfService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String provider;
    private final String keyId;
    private final String keySecret;

    public PaymentService(PaymentRepository paymentRepo,
                          RefundRepository refundRepo,
                          InvoiceRepository invoiceRepo,
                          BookingClient bookingClient,
                          InvoicePdfService pdfService,
                          KafkaTemplate<String, Object> kafkaTemplate,
                          @Value("${app.payment.provider:MOCK}") String provider,
                          @Value("${app.payment.razorpay-key-id:rzp_test_mock}") String keyId,
                          @Value("${app.payment.razorpay-key-secret:mock_secret_key_rentwheels}") String keySecret) {
        this.paymentRepo = paymentRepo;
        this.refundRepo = refundRepo;
        this.invoiceRepo = invoiceRepo;
        this.bookingClient = bookingClient;
        this.pdfService = pdfService;
        this.kafkaTemplate = kafkaTemplate;
        this.provider = provider.toUpperCase();
        this.keyId = keyId;
        this.keySecret = keySecret;
    }

    @Transactional
    public OrderResponse createOrder(CreateOrderRequest req, String idempotencyKey, UserPrincipal principal) {
        String idemKey = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey.trim()
                : "ORD-" + req.bookingId() + "-" + principal.userId();

        // Idempotent replay protection
        var existing = paymentRepo.findByIdempotencyKey(idemKey);
        if (existing.isPresent()) {
            Payment p = existing.get();
            String hint = "MOCK".equals(p.getProvider()) ? hmacSha256(p.getProviderOrderId() + "|pay_mock_" + p.getId(), keySecret) : null;
            return new OrderResponse(p.getId(), p.getPaymentReference(), p.getBookingId(), p.getBookingCode(),
                    p.getProvider(), keyId, p.getProviderOrderId(), p.getAmount(), p.getCurrency(), p.getStatus(), hint);
        }

        // Always fetch authoritative amount from booking-service (never trust client).
        BookingSummary booking = fetchBooking(req.bookingId());
        if (!principal.isAdmin() && !booking.customerId().equals(principal.userId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Not allowed to pay for this booking");
        }
        if (!List.of("AWAITING_PAYMENT", "PENDING").contains(booking.status())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Booking is not awaiting payment (status: " + booking.status() + ")");
        }

        Payment p = new Payment();
        p.setPaymentReference("PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        p.setBookingId(booking.id());
        p.setBookingCode(booking.bookingCode());
        p.setCustomerId(booking.customerId());
        p.setCustomerName(booking.customerName());
        p.setCustomerEmail(booking.customerEmail());
        p.setIdempotencyKey(idemKey);
        p.setProvider(provider);
        p.setProviderOrderId("order_" + UUID.randomUUID().toString().replace("-", "").substring(0, 14));
        p.setAmount(booking.totalAmount());
        p.setCurrency("INR");
        p.setPaymentMethod(req.paymentMethod() != null ? req.paymentMethod() : "CARD");
        p.setStatus("CREATED");
        p = paymentRepo.save(p);

        String mockHint = "MOCK".equals(provider)
                ? hmacSha256(p.getProviderOrderId() + "|pay_mock_" + p.getId(), keySecret)
                : null;
        return new OrderResponse(p.getId(), p.getPaymentReference(), p.getBookingId(), p.getBookingCode(),
                p.getProvider(), keyId, p.getProviderOrderId(), p.getAmount(), p.getCurrency(), p.getStatus(), mockHint);
    }

    @Transactional
    public PaymentDto verifyAndCapture(VerifyPaymentRequest req, UserPrincipal principal) {
        Payment p = paymentRepo.findByProviderOrderId(req.orderId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment order not found"));

        if (!principal.isAdmin() && !p.getCustomerId().equals(principal.userId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
        }
        if ("SUCCEEDED".equals(p.getStatus())) {
            return toDto(p);
        }

        String expectedSig = hmacSha256(req.orderId() + "|" + req.paymentId(), keySecret);
        boolean valid = MessageDigest.isEqual(
                expectedSig.getBytes(StandardCharsets.UTF_8),
                req.signature().getBytes(StandardCharsets.UTF_8));
        if (!valid) {
            p.setStatus("FAILED");
            p.setFailureReason("Invalid payment signature");
            paymentRepo.save(p);
            publishEvent("payment.failed", "PAYMENT_FAILED", p, "Payment verification failed for " + p.getBookingCode());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment signature verification failed");
        }

        p.setProviderPaymentId(req.paymentId());
        p.setProviderSignature(req.signature());
        if (req.paymentMethod() != null) p.setPaymentMethod(req.paymentMethod());
        p.setStatus("SUCCEEDED");
        p.setPaidAt(Instant.now());
        p = paymentRepo.save(p);

        createInvoiceForPayment(p);
        publishEvent("payment.succeeded", "PAYMENT_SUCCEEDED", p,
                "Payment of ₹" + p.getAmount() + " succeeded for booking " + p.getBookingCode());
        return toDto(p);
    }

    @Transactional
    public PaymentDto markFailed(Long id, FailPaymentRequest req, UserPrincipal principal) {
        Payment p = paymentRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (!principal.isAdmin() && !p.getCustomerId().equals(principal.userId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
        }
        p.setStatus("FAILED");
        p.setFailureReason(req != null && req.reason() != null ? req.reason() : "Payment cancelled by user");
        p = paymentRepo.save(p);
        publishEvent("payment.failed", "PAYMENT_FAILED", p, "Payment failed for booking " + p.getBookingCode());
        return toDto(p);
    }

    @Transactional
    public RefundDto issueRefund(RefundRequest req, UserPrincipal admin) {
        Payment p = paymentRepo.findById(req.paymentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment not found"));
        if (!List.of("SUCCEEDED", "PARTIALLY_REFUNDED").contains(p.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Only succeeded payments can be refunded");
        }
        BigDecimal alreadyRefunded = refundRepo.findByPaymentId(p.getId()).stream()
                .map(Refund::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (alreadyRefunded.add(req.amount()).compareTo(p.getAmount()) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Refund amount exceeds refundable balance");
        }

        Refund r = new Refund();
        r.setRefundReference("REF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        r.setPayment(p);
        r.setBookingId(p.getBookingId());
        r.setCustomerId(p.getCustomerId());
        r.setAmount(req.amount());
        r.setReason(req.reason());
        r.setStatus("PROCESSED");
        r.setProcessedBy(admin.userId());
        r.setProcessedAt(Instant.now());
        r = refundRepo.save(r);

        p.setStatus(alreadyRefunded.add(req.amount()).compareTo(p.getAmount()) == 0 ? "REFUNDED" : "PARTIALLY_REFUNDED");
        paymentRepo.save(p);

        publishEvent("refund.processed", "REFUND_PROCESSED", p,
                "Refund of ₹" + req.amount() + " processed for booking " + p.getBookingCode());
        return toRefundDto(r);
    }

    public PageResponse<PaymentDto> myPayments(Long customerId, Pageable pageable) {
        return PageResponse.from(paymentRepo.findByCustomerIdOrderByCreatedAtDesc(customerId, pageable).map(this::toDto));
    }

    public PageResponse<PaymentDto> allPayments(Pageable pageable) {
        return PageResponse.from(paymentRepo.findAllByOrderByCreatedAtDesc(pageable).map(this::toDto));
    }

    public List<RefundDto> allRefunds() {
        return refundRepo.findAllByOrderByCreatedAtDesc().stream().map(this::toRefundDto).toList();
    }

    public InvoiceDto getInvoiceByBooking(Long bookingId, UserPrincipal principal) {
        Invoice inv = findInvoice(bookingId, principal);
        return new InvoiceDto(inv.getId(), inv.getInvoiceNumber(), inv.getBookingId(), inv.getBookingCode(),
                inv.getVehicleName(), inv.getCustomerName(), inv.getCustomerEmail(),
                inv.getSubtotal(), inv.getDiscountAmount(), inv.getTaxAmount(), inv.getDepositAmount(),
                inv.getExtraCharges(), inv.getTotalAmount(), inv.getIssuedAt());
    }

    public byte[] getInvoicePdf(Long bookingId, UserPrincipal principal) {
        return pdfService.generateInvoicePdf(findInvoice(bookingId, principal));
    }

    public Map<String, Object> getRevenueStats() {
        BigDecimal gross = paymentRepo.sumSucceededRevenue();
        BigDecimal refunds = refundRepo.sumProcessedRefunds();
        return Map.of(
                "grossRevenue", gross,
                "totalRefunds", refunds,
                "netRevenue", gross.subtract(refunds),
                "succeededCount", paymentRepo.countByStatus("SUCCEEDED"),
                "failedCount", paymentRepo.countByStatus("FAILED"),
                "refundedCount", paymentRepo.countByStatus("REFUNDED")
        );
    }

    private Invoice findInvoice(Long bookingId, UserPrincipal principal) {
        Invoice inv = invoiceRepo.findFirstByBookingIdOrderByIssuedAtDesc(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invoice not found for booking"));
        if (!principal.isAdmin() && !inv.getCustomerId().equals(principal.userId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied");
        }
        return inv;
    }

    private void createInvoiceForPayment(Payment p) {
        Invoice inv = new Invoice();
        inv.setInvoiceNumber("INV-" + p.getBookingCode() + "-" + p.getId());
        inv.setBookingId(p.getBookingId());
        inv.setBookingCode(p.getBookingCode());
        inv.setPayment(p);
        inv.setCustomerId(p.getCustomerId());
        inv.setCustomerName(p.getCustomerName());
        inv.setCustomerEmail(p.getCustomerEmail());
        try {
            BookingSummary b = fetchBooking(p.getBookingId());
            inv.setVehicleName(b.vehicleName());
            inv.setSubtotal(nz(b.baseAmount()).add(nz(b.seasonalAdjustment())));
            inv.setDiscountAmount(nz(b.discountAmount()));
            inv.setTaxAmount(nz(b.taxAmount()));
            inv.setDepositAmount(nz(b.securityDeposit()));
            inv.setExtraCharges(nz(b.lateFee()).add(nz(b.extraKmCharge())).add(nz(b.fuelCharge())).add(nz(b.damageCharge())));
        } catch (Exception ex) {
            inv.setVehicleName("Rental Vehicle");
            inv.setSubtotal(p.getAmount());
        }
        inv.setTotalAmount(p.getAmount());
        invoiceRepo.save(inv);
    }

    private BookingSummary fetchBooking(Long bookingId) {
        var resp = bookingClient.getBooking(bookingId);
        if (resp == null || resp.data() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found");
        }
        return resp.data();
    }

    private void publishEvent(String routingKey, String eventType, Payment p, String message) {
        try {
            Map<String, Object> evt = new HashMap<>();
            evt.put("eventType", eventType);
            evt.put("userId", p.getCustomerId());
            evt.put("recipientEmail", p.getCustomerEmail());
            evt.put("bookingId", p.getBookingId());
            evt.put("bookingCode", p.getBookingCode());
            evt.put("paymentReference", p.getPaymentReference());
            evt.put("title", "Payment " + p.getStatus());
            evt.put("message", message);
            evt.put("referenceType", "PAYMENT");
            evt.put("referenceId", String.valueOf(p.getId()));
            kafkaTemplate.send(KafkaConfig.PAYMENT_EVENTS_TOPIC, String.valueOf(p.getBookingId()), evt);
        } catch (Exception ex) {
            log.warn("Could not publish {} Kafka event: {}", routingKey, ex.getMessage());
        }
    }

    public static String hmacSha256(String data, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("HMAC calculation failed", ex);
        }
    }

    private BigDecimal nz(BigDecimal v) { return v != null ? v : BigDecimal.ZERO; }

    private PaymentDto toDto(Payment p) {
        return new PaymentDto(p.getId(), p.getPaymentReference(), p.getBookingId(), p.getBookingCode(),
                p.getCustomerId(), p.getCustomerName(), p.getProvider(), p.getProviderOrderId(),
                p.getProviderPaymentId(), p.getAmount(), p.getCurrency(), p.getPaymentMethod(),
                p.getStatus(), p.getFailureReason(), p.getPaidAt(), p.getCreatedAt());
    }

    private RefundDto toRefundDto(Refund r) {
        return new RefundDto(r.getId(), r.getRefundReference(), r.getPayment().getId(), r.getBookingId(),
                r.getCustomerId(), r.getAmount(), r.getReason(), r.getStatus(), r.getProcessedBy(), r.getProcessedAt());
    }
}
