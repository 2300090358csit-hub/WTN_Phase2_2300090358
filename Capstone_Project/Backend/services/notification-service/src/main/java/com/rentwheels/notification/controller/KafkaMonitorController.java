package com.rentwheels.notification.controller;

import com.rentwheels.notification.config.KafkaConfig;
import com.rentwheels.notification.entity.Notification;
import com.rentwheels.notification.repository.NotificationRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.apache.kafka.clients.admin.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/notifications/kafka")
@PreAuthorize("hasRole('ADMIN')")
public class KafkaMonitorController {

    public record ApiEnvelope<T>(boolean success, String message, T data, Instant timestamp) {
        static <T> ApiEnvelope<T> ok(T data) { return new ApiEnvelope<>(true, "Success", data, Instant.now()); }
        static <T> ApiEnvelope<T> ok(String msg, T data) { return new ApiEnvelope<>(true, msg, data, Instant.now()); }
    }

    public record PublishTestEventRequest(
            @NotBlank String topic,
            @NotBlank String eventType,
            @NotBlank String title,
            @NotBlank String message,
            Long userId,
            String recipientEmail
    ) {}

    private record TopicMeta(String name, String producer, String partitionKey, List<String> consumerGroups, String description) {}

    private static final List<TopicMeta> TOPIC_CATALOG = List.of(
            new TopicMeta(KafkaConfig.BOOKING_EVENTS_TOPIC, "booking-service", "bookingId",
                    List.of("vehicle-service-group", "notification-service-group"),
                    "Booking lifecycle events (created, confirmed, cancelled, status changes)"),
            new TopicMeta(KafkaConfig.PAYMENT_EVENTS_TOPIC, "payment-service", "bookingId",
                    List.of("booking-service-group", "notification-service-group"),
                    "Payment order verification, capture, failure, and refund events"),
            new TopicMeta(KafkaConfig.USER_EVENTS_TOPIC, "user-service", "userId",
                    List.of("notification-service-group"),
                    "Customer document upload and driving licence verification events"),
            new TopicMeta(KafkaConfig.MAINTENANCE_EVENTS_TOPIC, "maintenance-service", "vehicleId",
                    List.of("vehicle-service-group", "notification-service-group"),
                    "Vehicle servicing, inspection damage alerts, and completion events")
    );

    private static final List<String> KNOWN_GROUPS = List.of(
            "booking-service-group",
            "vehicle-service-group",
            "notification-service-group"
    );

    private final NotificationRepository repo;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String bootstrapServers;

    public KafkaMonitorController(
            NotificationRepository repo,
            KafkaTemplate<String, Object> kafkaTemplate,
            @Value("${spring.kafka.bootstrap-servers:localhost:9092}") String bootstrapServers) {
        this.repo = repo;
        this.kafkaTemplate = kafkaTemplate;
        this.bootstrapServers = bootstrapServers;
    }

    @GetMapping("/overview")
    public ResponseEntity<ApiEnvelope<Map<String, Object>>> overview() {
        List<Notification> recent = repo.findTop50ByOrderByCreatedAtDesc();
        long totalEvents = repo.count();

        Map<String, Long> eventsByType = recent.stream()
                .collect(Collectors.groupingBy(Notification::getEventType, LinkedHashMap::new, Collectors.counting()));
        Map<String, Long> eventsByTopic = new LinkedHashMap<>();
        for (TopicMeta tm : TOPIC_CATALOG) {
            eventsByTopic.put(tm.name(), recent.stream().filter(n -> tm.name().equals(inferTopic(n.getEventType()))).count());
        }

        boolean brokerConnected = false;
        String clusterId = null;
        int brokerCount = 0;
        String brokerError = null;
        Map<String, TopicDescription> liveTopics = new HashMap<>();
        Map<String, ConsumerGroupDescription> liveGroups = new HashMap<>();

        Properties props = new Properties();
        props.put(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrapServers);
        props.put(AdminClientConfig.REQUEST_TIMEOUT_MS_CONFIG, 2000);
        props.put(AdminClientConfig.DEFAULT_API_TIMEOUT_MS_CONFIG, 2500);

        try (AdminClient admin = AdminClient.create(props)) {
            DescribeClusterResult cluster = admin.describeCluster();
            clusterId = cluster.clusterId().get(2, TimeUnit.SECONDS);
            brokerCount = cluster.nodes().get(2, TimeUnit.SECONDS).size();
            brokerConnected = true;

            Set<String> topicNames = TOPIC_CATALOG.stream().map(TopicMeta::name).collect(Collectors.toSet());
            try {
                liveTopics.putAll(admin.describeTopics(topicNames).allTopicNames().get(2, TimeUnit.SECONDS));
            } catch (Exception ignored) {
                // Topic may not exist yet until first produce
            }
            try {
                liveGroups.putAll(admin.describeConsumerGroups(KNOWN_GROUPS).all().get(2, TimeUnit.SECONDS));
            } catch (Exception ignored) {
                // Group metadata may still be initializing
            }
        } catch (Exception ex) {
            brokerError = ex.getMessage() != null ? ex.getMessage() : "Kafka broker unreachable at " + bootstrapServers;
        }

        List<Map<String, Object>> topicsOut = new ArrayList<>();
        for (TopicMeta meta : TOPIC_CATALOG) {
            TopicDescription td = liveTopics.get(meta.name());
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", meta.name());
            row.put("producer", meta.producer());
            row.put("partitionKey", meta.partitionKey());
            row.put("consumerGroups", meta.consumerGroups());
            row.put("description", meta.description());
            row.put("partitions", td != null ? td.partitions().size() : 3);
            row.put("replicationFactor", (td != null && !td.partitions().isEmpty()) ? td.partitions().get(0).replicas().size() : 1);
            row.put("status", td != null ? "ACTIVE" : (brokerConnected ? "AUTO_CREATE" : "OFFLINE"));
            row.put("eventCount", eventsByTopic.getOrDefault(meta.name(), 0L));
            topicsOut.add(row);
        }

        List<Map<String, Object>> groupsOut = new ArrayList<>();
        for (String gid : KNOWN_GROUPS) {
            ConsumerGroupDescription gd = liveGroups.get(gid);
            List<String> subscribed = TOPIC_CATALOG.stream()
                    .filter(t -> t.consumerGroups().contains(gid))
                    .map(TopicMeta::name)
                    .toList();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("groupId", gid);
            row.put("state", gd != null ? gd.state().toString() : (brokerConnected ? "EMPTY" : "OFFLINE"));
            row.put("members", gd != null ? gd.members().size() : 0);
            row.put("subscribedTopics", subscribed);
            groupsOut.add(row);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("brokerConnected", brokerConnected);
        payload.put("bootstrapServers", bootstrapServers);
        payload.put("clusterId", clusterId);
        payload.put("brokerCount", brokerCount);
        payload.put("brokerError", brokerError);
        payload.put("totalEventsConsumed", totalEvents);
        payload.put("topics", topicsOut);
        payload.put("consumerGroups", groupsOut);
        payload.put("eventsByType", eventsByType);
        payload.put("eventsByTopic", eventsByTopic);
        payload.put("checkedAt", Instant.now().toString());
        return ResponseEntity.ok(ApiEnvelope.ok(payload));
    }

    @GetMapping("/events")
    public ResponseEntity<ApiEnvelope<List<Map<String, Object>>>> recentEvents(
            @RequestParam(required = false) String eventType) {
        List<Map<String, Object>> list = repo.findTop50ByOrderByCreatedAtDesc().stream()
                .filter(n -> eventType == null || eventType.isBlank() || eventType.equalsIgnoreCase(n.getEventType()))
                .map(n -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", n.getId());
                    m.put("topic", inferTopic(n.getEventType()));
                    m.put("eventType", n.getEventType());
                    m.put("title", n.getTitle());
                    m.put("message", n.getMessage());
                    m.put("userId", n.getUserId());
                    m.put("recipientEmail", n.getRecipientEmail());
                    m.put("referenceType", n.getReferenceType());
                    m.put("referenceId", n.getReferenceId());
                    m.put("emailSent", n.isEmailSent());
                    m.put("createdAt", n.getCreatedAt());
                    return m;
                })
                .toList();
        return ResponseEntity.ok(ApiEnvelope.ok(list));
    }

    @PostMapping("/test-event")
    public ResponseEntity<ApiEnvelope<Map<String, Object>>> publishTestEvent(@Valid @RequestBody PublishTestEventRequest req) {
        String topic = req.topic().trim();
        boolean validTopic = TOPIC_CATALOG.stream().anyMatch(t -> t.name().equals(topic));
        if (!validTopic) {
            return ResponseEntity.badRequest().body(new ApiEnvelope<>(false, "Unknown Kafka topic: " + topic, null, Instant.now()));
        }

        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventType", req.eventType().trim().toUpperCase());
        event.put("title", req.title().trim());
        event.put("message", req.message().trim());
        event.put("userId", req.userId() != null ? req.userId() : 1L);
        event.put("recipientEmail", req.recipientEmail() != null ? req.recipientEmail() : "admin@rentwheels.com");
        event.put("referenceType", "KAFKA_DEMO");
        event.put("referenceId", "DEMO-" + System.currentTimeMillis());
        event.put("publishedAt", Instant.now().toString());

        try {
            String key = String.valueOf(event.get("referenceId"));
            var result = kafkaTemplate.send(topic, key, event).get(3, TimeUnit.SECONDS);
            var meta = result.getRecordMetadata();
            Map<String, Object> ack = new LinkedHashMap<>();
            ack.put("topic", meta.topic());
            ack.put("partition", meta.partition());
            ack.put("offset", meta.offset());
            ack.put("key", key);
            ack.put("payload", event);
            return ResponseEntity.ok(ApiEnvelope.ok("Event published to Kafka topic " + topic, ack));
        } catch (Exception ex) {
            return ResponseEntity.status(503).body(new ApiEnvelope<>(
                    false,
                    "Kafka broker at " + bootstrapServers + " is offline. Start Apache Kafka on port 9092 to publish live events.",
                    null,
                    Instant.now()
            ));
        }
    }

    private String inferTopic(String eventType) {
        if (eventType == null) return KafkaConfig.BOOKING_EVENTS_TOPIC;
        String upper = eventType.toUpperCase();
        if (upper.startsWith("PAYMENT") || upper.startsWith("REFUND")) return KafkaConfig.PAYMENT_EVENTS_TOPIC;
        if (upper.startsWith("DOCUMENT") || upper.startsWith("USER")) return KafkaConfig.USER_EVENTS_TOPIC;
        if (upper.startsWith("MAINTENANCE") || upper.startsWith("INSPECTION")) return KafkaConfig.MAINTENANCE_EVENTS_TOPIC;
        return KafkaConfig.BOOKING_EVENTS_TOPIC;
    }
}
