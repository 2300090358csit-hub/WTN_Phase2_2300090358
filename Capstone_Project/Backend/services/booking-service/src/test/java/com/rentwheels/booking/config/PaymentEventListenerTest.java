package com.rentwheels.booking.config;

import com.rentwheels.booking.service.BookingService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.mockito.Mockito.*;

class PaymentEventListenerTest {

    @Test
    void confirmsBookingOnKafkaPaymentSucceeded() {
        BookingService bookingService = mock(BookingService.class);
        var listener = new KafkaConfig.PaymentEventListener(bookingService);

        listener.onPaymentEvent(Map.of(
                "eventType", "PAYMENT_SUCCEEDED",
                "bookingId", 101L,
                "paymentReference", "PAY-ABC123"
        ));

        verify(bookingService).confirmAfterPayment(101L, "PAY-ABC123");
    }

    @Test
    void ignoresNonSucceededPaymentEvents() {
        BookingService bookingService = mock(BookingService.class);
        var listener = new KafkaConfig.PaymentEventListener(bookingService);

        listener.onPaymentEvent(Map.of(
                "eventType", "PAYMENT_FAILED",
                "bookingId", 101L
        ));

        verify(bookingService, never()).confirmAfterPayment(anyLong(), anyString());
    }
}
