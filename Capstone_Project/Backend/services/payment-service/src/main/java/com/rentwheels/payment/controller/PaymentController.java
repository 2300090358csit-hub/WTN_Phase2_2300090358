package com.rentwheels.payment.controller;

import com.rentwheels.payment.dto.ApiResponse;
import com.rentwheels.payment.dto.ApiResponse.*;
import com.rentwheels.payment.security.SecurityConfig.UserPrincipal;
import com.rentwheels.payment.service.PaymentService;
import jakarta.validation.Valid;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class PaymentController {

    private final PaymentService service;

    public PaymentController(PaymentService service) {
        this.service = service;
    }

    @PostMapping("/payments/orders")
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest req,
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Payment order created", service.createOrder(req, idempotencyKey, principal)));
    }

    @PostMapping("/payments/verify")
    public ResponseEntity<ApiResponse<PaymentDto>> verify(
            @Valid @RequestBody VerifyPaymentRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("Payment verified", service.verifyAndCapture(req, principal)));
    }

    @PostMapping("/payments/{id}/fail")
    public ResponseEntity<ApiResponse<PaymentDto>> fail(
            @PathVariable Long id,
            @RequestBody(required = false) FailPaymentRequest req,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok("Payment marked failed", service.markFailed(id, req, principal)));
    }

    @GetMapping("/payments/me")
    public ResponseEntity<ApiResponse<PageResponse<PaymentDto>>> myPayments(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(service.myPayments(principal.userId(), PageRequest.of(page, Math.min(size, 100)))));
    }

    @GetMapping("/payments")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<PageResponse<PaymentDto>>> allPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(service.allPayments(PageRequest.of(page, Math.min(size, 100)))));
    }

    @GetMapping("/payments/stats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Map<String, Object>>> stats() {
        return ResponseEntity.ok(ApiResponse.ok(service.getRevenueStats()));
    }

    @PostMapping("/refunds")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<RefundDto>> refund(
            @Valid @RequestBody RefundRequest req,
            @AuthenticationPrincipal UserPrincipal admin) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Refund processed", service.issueRefund(req, admin)));
    }

    @GetMapping("/refunds")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<RefundDto>>> allRefunds() {
        return ResponseEntity.ok(ApiResponse.ok(service.allRefunds()));
    }

    @GetMapping("/invoices/booking/{bookingId}")
    public ResponseEntity<ApiResponse<InvoiceDto>> invoice(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(service.getInvoiceByBooking(bookingId, principal)));
    }

    @GetMapping("/invoices/booking/{bookingId}/pdf")
    public ResponseEntity<byte[]> invoicePdf(
            @PathVariable Long bookingId,
            @AuthenticationPrincipal UserPrincipal principal) {
        byte[] pdf = service.getInvoicePdf(bookingId, principal);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"RentWheels-Invoice-" + bookingId + ".pdf\"")
                .body(pdf);
    }
}
