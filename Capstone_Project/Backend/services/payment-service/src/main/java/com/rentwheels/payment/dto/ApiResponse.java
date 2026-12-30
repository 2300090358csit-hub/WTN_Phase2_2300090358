package com.rentwheels.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.domain.Page;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record ApiResponse<T>(boolean success, String message, T data, Instant timestamp) {
    public static <T> ApiResponse<T> ok(T data) { return new ApiResponse<>(true, "Success", data, Instant.now()); }
    public static <T> ApiResponse<T> ok(String msg, T data) { return new ApiResponse<>(true, msg, data, Instant.now()); }
    public static <T> ApiResponse<T> error(String msg) { return new ApiResponse<>(false, msg, null, Instant.now()); }

    public record PageResponse<E>(List<E> content, int page, int size, long totalElements, int totalPages, boolean last) {
        public static <E> PageResponse<E> from(Page<E> p) {
            return new PageResponse<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages(), p.isLast());
        }
    }

    public record CreateOrderRequest(@NotNull Long bookingId, String paymentMethod) {}

    public record VerifyPaymentRequest(
            @NotBlank String orderId,
            @NotBlank String paymentId,
            @NotBlank String signature,
            String paymentMethod
    ) {}

    public record FailPaymentRequest(String reason) {}

    public record RefundRequest(
            @NotNull Long paymentId,
            @NotNull @DecimalMin("1.00") BigDecimal amount,
            String reason
    ) {}

    public record OrderResponse(
            Long paymentId, String paymentReference, Long bookingId, String bookingCode,
            String provider, String providerKeyId, String providerOrderId,
            BigDecimal amount, String currency, String status, String mockSignatureHint
    ) {}

    public record PaymentDto(
            Long id, String paymentReference, Long bookingId, String bookingCode,
            Long customerId, String customerName, String provider, String providerOrderId,
            String providerPaymentId, BigDecimal amount, String currency, String paymentMethod,
            String status, String failureReason, Instant paidAt, Instant createdAt
    ) {}

    public record RefundDto(
            Long id, String refundReference, Long paymentId, Long bookingId, Long customerId,
            BigDecimal amount, String reason, String status, Long processedBy, Instant processedAt
    ) {}

    public record InvoiceDto(
            Long id, String invoiceNumber, Long bookingId, String bookingCode,
            String vehicleName, String customerName, String customerEmail,
            BigDecimal subtotal, BigDecimal discountAmount, BigDecimal taxAmount,
            BigDecimal depositAmount, BigDecimal extraCharges, BigDecimal totalAmount, Instant issuedAt
    ) {}
}
