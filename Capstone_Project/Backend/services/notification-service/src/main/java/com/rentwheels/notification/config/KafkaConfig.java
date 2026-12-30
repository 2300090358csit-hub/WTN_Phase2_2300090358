package com.rentwheels.notification.config;

import com.rentwheels.notification.entity.Notification;
import com.rentwheels.notification.repository.NotificationRepository;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

import java.util.Map;

@Configuration
public class KafkaConfig {
    public static final String BOOKING_EVENTS_TOPIC = "booking-events";
    public static final String PAYMENT_EVENTS_TOPIC = "payment-events";
    public static final String USER_EVENTS_TOPIC = "user-events";
    public static final String MAINTENANCE_EVENTS_TOPIC = "maintenance-events";

    @Bean public NewTopic bookingEventsTopic() { return TopicBuilder.name(BOOKING_EVENTS_TOPIC).partitions(3).replicas(1).build(); }
    @Bean public NewTopic paymentEventsTopic() { return TopicBuilder.name(PAYMENT_EVENTS_TOPIC).partitions(3).replicas(1).build(); }
    @Bean public NewTopic userEventsTopic() { return TopicBuilder.name(USER_EVENTS_TOPIC).partitions(3).replicas(1).build(); }
    @Bean public NewTopic maintenanceEventsTopic() { return TopicBuilder.name(MAINTENANCE_EVENTS_TOPIC).partitions(3).replicas(1).build(); }

    @Component
    public static class NotificationEventListener {
        private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);
        private final NotificationRepository repo;
        private final JavaMailSender mailSender;
        private final boolean mailEnabled;
        private final String mailFrom;

        public NotificationEventListener(
                NotificationRepository repo,
                @Autowired(required = false) JavaMailSender mailSender,
                @Value("${app.mail.enabled:false}") boolean mailEnabled,
                @Value("${app.mail.from:noreply@rentwheels.local}") String mailFrom) {
            this.repo = repo;
            this.mailSender = mailSender;
            this.mailEnabled = mailEnabled;
            this.mailFrom = mailFrom;
        }

        @KafkaListener(
                topics = {BOOKING_EVENTS_TOPIC, PAYMENT_EVENTS_TOPIC, USER_EVENTS_TOPIC, MAINTENANCE_EVENTS_TOPIC},
                groupId = "notification-service-group"
        )
        public void onEvent(Map<String, Object> event) {
            Notification n = new Notification();
            if (event.get("userId") != null) {
                n.setUserId(Long.valueOf(String.valueOf(event.get("userId"))));
            }
            n.setRecipientEmail(str(event.get("recipientEmail")));
            n.setEventType(str(event.getOrDefault("eventType", "SYSTEM_EVENT")));
            n.setTitle(str(event.getOrDefault("title", "RentWheels Update")));
            n.setMessage(str(event.getOrDefault("message", "You have a new update from RentWheels.")));
            n.setReferenceType(str(event.get("referenceType")));
            n.setReferenceId(str(event.get("referenceId")));
            n.setChannel("IN_APP");

            if (mailEnabled && mailSender != null && n.getRecipientEmail() != null && !n.getRecipientEmail().isBlank()) {
                try {
                    SimpleMailMessage msg = new SimpleMailMessage();
                    msg.setFrom(mailFrom);
                    msg.setTo(n.getRecipientEmail());
                    msg.setSubject("[RentWheels] " + n.getTitle());
                    msg.setText(n.getMessage());
                    mailSender.send(msg);
                    n.setEmailSent(true);
                } catch (Exception ex) {
                    n.setEmailError(ex.getMessage());
                    log.warn("Email send failed: {}", ex.getMessage());
                }
            } else if (n.getRecipientEmail() != null) {
                log.info("Kafka notification (SMTP disabled) -> to={} subject='{}' body='{}'",
                        n.getRecipientEmail(), n.getTitle(), n.getMessage());
            }

            repo.save(n);
        }

        private String str(Object o) { return o == null ? null : String.valueOf(o); }
    }
}
