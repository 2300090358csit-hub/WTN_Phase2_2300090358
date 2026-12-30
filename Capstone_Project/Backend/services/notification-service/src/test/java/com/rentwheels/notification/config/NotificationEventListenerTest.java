package com.rentwheels.notification.config;

import com.rentwheels.notification.entity.Notification;
import com.rentwheels.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class NotificationEventListenerTest {

    @Test
    void persistsIncomingKafkaEvent() {
        NotificationRepository repo = mock(NotificationRepository.class);
        var listener = new KafkaConfig.NotificationEventListener(repo, null, false, "noreply@rentwheels.local");
        listener.onEvent(Map.of(
                "userId", 3,
                "recipientEmail", "customer@rentwheels.com",
                "eventType", "BOOKING_CONFIRMED",
                "title", "Booking Confirmed",
                "message", "Your ride is confirmed",
                "referenceType", "BOOKING",
                "referenceId", "42"
        ));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(repo).save(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("BOOKING_CONFIRMED");
        assertThat(captor.getValue().getUserId()).isEqualTo(3L);
        assertThat(captor.getValue().isRead()).isFalse();
    }
}
