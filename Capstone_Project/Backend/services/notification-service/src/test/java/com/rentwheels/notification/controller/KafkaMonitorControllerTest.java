package com.rentwheels.notification.controller;

import com.rentwheels.notification.entity.Notification;
import com.rentwheels.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KafkaMonitorControllerTest {

    @Test
    void returnsRecentEventsMappedWithInferredKafkaTopics() {
        NotificationRepository repo = mock(NotificationRepository.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);

        Notification n1 = new Notification();
        n1.setEventType("PAYMENT_SUCCEEDED");
        n1.setTitle("Payment OK");
        n1.setMessage("Paid ₹2500");

        Notification n2 = new Notification();
        n2.setEventType("MAINTENANCE_CREATED");
        n2.setTitle("Oil change");
        n2.setMessage("Scheduled");

        when(repo.findTop50ByOrderByCreatedAtDesc()).thenReturn(List.of(n1, n2));

        var ctrl = new KafkaMonitorController(repo, kafka, "localhost:9092");
        var resp = ctrl.recentEvents(null).getBody();

        assertThat(resp).isNotNull();
        assertThat(resp.data()).hasSize(2);
        assertThat(resp.data().get(0).get("topic")).isEqualTo("payment-events");
        assertThat(resp.data().get(1).get("topic")).isEqualTo("maintenance-events");
    }

    @Test
    void rejectsUnknownKafkaTopicOnTestPublish() {
        NotificationRepository repo = mock(NotificationRepository.class);
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);

        var ctrl = new KafkaMonitorController(repo, kafka, "localhost:9092");
        var res = ctrl.publishTestEvent(new KafkaMonitorController.PublishTestEventRequest(
                "invalid-topic", "DEMO", "Title", "Body", 1L, "a@b.com"));

        assertThat(res.getStatusCode().value()).isEqualTo(400);
        assertThat(res.getBody()).isNotNull();
        assertThat(res.getBody().success()).isFalse();
    }
}
