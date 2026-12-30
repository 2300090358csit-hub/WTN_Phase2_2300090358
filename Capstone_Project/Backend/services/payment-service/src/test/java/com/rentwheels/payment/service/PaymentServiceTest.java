package com.rentwheels.payment.service;

import com.rentwheels.payment.client.BookingClient;
import com.rentwheels.payment.dto.ApiResponse.VerifyPaymentRequest;
import com.rentwheels.payment.entity.Payment;
import com.rentwheels.payment.repository.InvoiceRepository;
import com.rentwheels.payment.repository.PaymentRepository;
import com.rentwheels.payment.repository.RefundRepository;
import com.rentwheels.payment.security.SecurityConfig.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PaymentServiceTest {

    @Test
    void verifyRejectsTamperedSignature() {
        PaymentRepository payRepo = mock(PaymentRepository.class);
        Payment p = new Payment();
        p.setCustomerId(1L);
        p.setBookingId(5L);
        p.setBookingCode("RW-TEST");
        p.setProviderOrderId("order_123");
        p.setAmount(new BigDecimal("2500.00"));
        p.setStatus("CREATED");
        when(payRepo.findByProviderOrderId("order_123")).thenReturn(Optional.of(p));

        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
        PaymentService svc = new PaymentService(payRepo, mock(RefundRepository.class), mock(InvoiceRepository.class),
                mock(BookingClient.class), new InvoicePdfService(), kafka,
                "MOCK", "key", "secret_123");

        assertThatThrownBy(() -> svc.verifyAndCapture(
                new VerifyPaymentRequest("order_123", "pay_999", "invalid_sig", "CARD"),
                new UserPrincipal(1L, "c@example.com", "CUSTOMER", "C")))
                .isInstanceOf(ResponseStatusException.class);
        assertThat(p.getStatus()).isEqualTo("FAILED");
    }

    @Test
    void verifySucceedsWithValidHmacSignature() {
        PaymentRepository payRepo = mock(PaymentRepository.class);
        InvoiceRepository invRepo = mock(InvoiceRepository.class);
        Payment p = new Payment();
        p.setCustomerId(1L);
        p.setBookingId(5L);
        p.setBookingCode("RW-TEST");
        p.setProviderOrderId("order_123");
        p.setAmount(new BigDecimal("2500.00"));
        p.setStatus("CREATED");
        when(payRepo.findByProviderOrderId("order_123")).thenReturn(Optional.of(p));
        when(payRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        String validSig = PaymentService.hmacSha256("order_123|pay_ok", "secret_123");
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
        PaymentService svc = new PaymentService(payRepo, mock(RefundRepository.class), invRepo,
                mock(BookingClient.class), new InvoicePdfService(), kafka,
                "MOCK", "key", "secret_123");

        var res = svc.verifyAndCapture(
                new VerifyPaymentRequest("order_123", "pay_ok", validSig, "UPI"),
                new UserPrincipal(1L, "c@example.com", "CUSTOMER", "C"));

        assertThat(res.status()).isEqualTo("SUCCEEDED");
        verify(invRepo).save(any());
    }
}
