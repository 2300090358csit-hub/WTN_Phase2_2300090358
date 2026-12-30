package com.rentwheels.vehicle.config;

import com.rentwheels.vehicle.repository.VehicleRepository;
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
    public static final String MAINTENANCE_EVENTS_TOPIC = "maintenance-events";

    @Bean
    public NewTopic bookingEventsTopic() {
        return TopicBuilder.name(BOOKING_EVENTS_TOPIC).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic maintenanceEventsTopic() {
        return TopicBuilder.name(MAINTENANCE_EVENTS_TOPIC).partitions(3).replicas(1).build();
    }

    @Component
    public static class VehicleEventListener {
        private static final Logger log = LoggerFactory.getLogger(VehicleEventListener.class);
        private final VehicleRepository vehicleRepo;

        public VehicleEventListener(VehicleRepository vehicleRepo) {
            this.vehicleRepo = vehicleRepo;
        }

        @KafkaListener(
                topics = {BOOKING_EVENTS_TOPIC, MAINTENANCE_EVENTS_TOPIC},
                groupId = "vehicle-service-group"
        )
        public void onEvent(Map<String, Object> event) {
            try {
                Object vidObj = event.get("vehicleId");
                String type = String.valueOf(event.getOrDefault("eventType", ""));
                if (vidObj == null) return;
                Long vehicleId = Long.valueOf(String.valueOf(vidObj));
                vehicleRepo.findById(vehicleId).ifPresent(v -> {
                    switch (type) {
                        case "BOOKING_CONFIRMED" -> v.setStatus("RESERVED");
                        case "BOOKING_ACTIVE" -> v.setStatus("RENTED");
                        case "BOOKING_COMPLETED", "BOOKING_CANCELLED", "BOOKING_REJECTED", "MAINTENANCE_COMPLETED" ->
                                v.setStatus("AVAILABLE");
                        case "MAINTENANCE_CREATED", "MAINTENANCE_IN_PROGRESS" -> v.setStatus("UNDER_MAINTENANCE");
                        default -> { return; }
                    }
                    vehicleRepo.save(v);
                    log.info("Kafka event {} updated vehicle {} status to {}", type, vehicleId, v.getStatus());
                });
            } catch (Exception ex) {
                log.warn("Failed processing Kafka vehicle event: {}", ex.getMessage());
            }
        }
    }
}
