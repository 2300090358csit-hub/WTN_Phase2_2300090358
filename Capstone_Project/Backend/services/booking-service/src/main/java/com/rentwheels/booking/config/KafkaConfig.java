package com.rentwheels.booking.config;

import com.rentwheels.booking.service.BookingService;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.stereotype.Component;
import java.util.Map;

@Configuration
public class KafkaConfig {
    public static final String BOOKING_EVENTS_TOPIC = "booking-events";
    public static final String PAYMENT_EVENTS_TOPIC = "payment-events";

    @Bean
    public NewTopic bookingEventsTopic() {
        return TopicBuilder.name(BOOKING_EVENTS_TOPIC).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic paymentEventsTopic() {
        return TopicBuilder.name(PAYMENT_EVENTS_TOPIC).partitions(3).replicas(1).build();
    }

    @Component
    public static class PaymentEventListener {
        private static final Logger log = LoggerFactory.getLogger(PaymentEventListener.class);
        private final BookingService bookingService;

        public PaymentEventListener(BookingService bookingService) {
            this.bookingService = bookingService;
        }

        @KafkaListener(topics = PAYMENT_EVENTS_TOPIC, groupId = "booking-service-group")
        public void onPaymentEvent(Map<String, Object> event) {
            try {
                String type = String.valueOf(event.getOrDefault("eventType", ""));
                if ("PAYMENT_SUCCEEDED".equals(type) && event.get("bookingId") != null) {
                    Long bookingId = Long.valueOf(String.valueOf(event.get("bookingId")));
                    String ref = String.valueOf(event.getOrDefault("paymentReference", "PAY"));
                    bookingService.confirmAfterPayment(bookingId, ref);
                    log.info("Kafka payment-events auto-confirmed booking {} ({})", bookingId, ref);
                }
            } catch (Exception ex) {
                log.warn("Failed to process Kafka payment event: {}", ex.getMessage());
            }
        }
    }
}
