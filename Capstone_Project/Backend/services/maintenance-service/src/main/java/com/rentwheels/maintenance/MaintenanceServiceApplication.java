package com.rentwheels.maintenance;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;

@SpringBootApplication
public class MaintenanceServiceApplication {
    public static final String MAINTENANCE_EVENTS_TOPIC = "maintenance-events";

    public static void main(String[] args) {
        SpringApplication.run(MaintenanceServiceApplication.class, args);
    }

    @Bean
    public NewTopic maintenanceEventsTopic() {
        return TopicBuilder.name(MAINTENANCE_EVENTS_TOPIC).partitions(3).replicas(1).build();
    }
}
