package com.rentwheels.maintenance.controller;

import com.rentwheels.maintenance.MaintenanceServiceApplication;
import com.rentwheels.maintenance.entity.Inspection;
import com.rentwheels.maintenance.entity.MaintenanceRecord;
import com.rentwheels.maintenance.repository.InspectionRepository;
import com.rentwheels.maintenance.repository.MaintenanceRepository;
import com.rentwheels.maintenance.security.SecurityConfig.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MaintenanceController {
    private static final Logger log = LoggerFactory.getLogger(MaintenanceController.class);

    public record ApiEnvelope<T>(boolean success, String message, T data, Instant timestamp) {
        static <T> ApiEnvelope<T> ok(T data) { return new ApiEnvelope<>(true, "Success", data, Instant.now()); }
        static <T> ApiEnvelope<T> ok(String m, T data) { return new ApiEnvelope<>(true, m, data, Instant.now()); }
    }
    public record MaintenanceRequest(
            @NotNull Long vehicleId, String vehicleName, @NotBlank String maintenanceType,
            @NotBlank String title, String description, BigDecimal cost,
            @NotNull LocalDate serviceDate, LocalDate nextServiceDate, String vendorName, String status) {}
    public record StatusRequest(@NotBlank String status) {}
    public record InspectionRequest(
            @NotNull Long bookingId, @NotNull Long vehicleId, @NotBlank String inspectionType,
            @Min(0) int odometerReading, @Min(0) @Max(100) int fuelLevelPercent,
            String exteriorCondition, String interiorCondition,
            boolean hasDamage, String damageDescription, BigDecimal estimatedDamageCost,
            int extraKmCount, String notes) {}

    private final MaintenanceRepository maintRepo;
    private final InspectionRepository inspRepo;
    private final KafkaTemplate<String, Object> kafkaTemplate;

    public MaintenanceController(MaintenanceRepository maintRepo, InspectionRepository inspRepo, KafkaTemplate<String, Object> kafkaTemplate) {
        this.maintRepo = maintRepo;
        this.inspRepo = inspRepo;
        this.kafkaTemplate = kafkaTemplate;
    }

    @GetMapping("/maintenance")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiEnvelope<List<MaintenanceRecord>>> list(@RequestParam(required = false) Long vehicleId) {
        List<MaintenanceRecord> list = vehicleId != null
                ? maintRepo.findByVehicleIdOrderByServiceDateDesc(vehicleId)
                : maintRepo.findAllByOrderByServiceDateDesc();
        return ResponseEntity.ok(ApiEnvelope.ok(list));
    }

    @GetMapping("/maintenance/stats")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiEnvelope<Map<String, Object>>> stats() {
        return ResponseEntity.ok(ApiEnvelope.ok(Map.of(
                "totalRecords", maintRepo.count(),
                "activeMaintenance", maintRepo.countByStatusIn(List.of("SCHEDULED", "IN_PROGRESS")),
                "totalMaintenanceCost", maintRepo.sumMaintenanceCost()
        )));
    }

    @PostMapping("/maintenance")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiEnvelope<MaintenanceRecord>> create(
            @Valid @RequestBody MaintenanceRequest req, @AuthenticationPrincipal UserPrincipal actor) {
        MaintenanceRecord r = new MaintenanceRecord();
        r.setVehicleId(req.vehicleId());
        r.setVehicleName(req.vehicleName());
        r.setMaintenanceType(req.maintenanceType().toUpperCase());
        r.setTitle(req.title());
        r.setDescription(req.description());
        r.setCost(req.cost() != null ? req.cost() : BigDecimal.ZERO);
        r.setServiceDate(req.serviceDate());
        r.setNextServiceDate(req.nextServiceDate());
        r.setVendorName(req.vendorName());
        r.setStatus(req.status() != null ? req.status().toUpperCase() : "IN_PROGRESS");
        r.setReportedBy(actor.userId());
        r = maintRepo.save(r);

        publishVehicleMaintenance("maintenance.created", "MAINTENANCE_" + ("COMPLETED".equals(r.getStatus()) ? "COMPLETED" : "CREATED"), r);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiEnvelope.ok("Maintenance record saved", r));
    }

    @PatchMapping("/maintenance/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiEnvelope<MaintenanceRecord>> updateStatus(@PathVariable Long id, @Valid @RequestBody StatusRequest req) {
        MaintenanceRecord r = maintRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Record not found"));
        r.setStatus(req.status().trim().toUpperCase());
        r = maintRepo.save(r);
        String key = "COMPLETED".equals(r.getStatus()) ? "maintenance.completed" : "maintenance.created";
        publishVehicleMaintenance(key, "MAINTENANCE_" + r.getStatus(), r);
        return ResponseEntity.ok(ApiEnvelope.ok("Maintenance status updated", r));
    }

    @GetMapping("/inspections")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiEnvelope<List<Inspection>>> listInspections() {
        return ResponseEntity.ok(ApiEnvelope.ok(inspRepo.findAllByOrderByInspectedAtDesc()));
    }

    @GetMapping("/inspections/booking/{bookingId}")
    public ResponseEntity<ApiEnvelope<List<Inspection>>> forBooking(@PathVariable Long bookingId) {
        return ResponseEntity.ok(ApiEnvelope.ok(inspRepo.findByBookingIdOrderByInspectedAtAsc(bookingId)));
    }

    @PostMapping("/inspections")
    @PreAuthorize("hasAnyRole('ADMIN','STAFF')")
    public ResponseEntity<ApiEnvelope<Inspection>> createInspection(
            @Valid @RequestBody InspectionRequest req, @AuthenticationPrincipal UserPrincipal actor) {
        Inspection i = new Inspection();
        i.setBookingId(req.bookingId());
        i.setVehicleId(req.vehicleId());
        i.setInspectionType(req.inspectionType().toUpperCase());
        i.setInspectorId(actor.userId());
        i.setInspectorName(actor.fullName() != null ? actor.fullName() : actor.email());
        i.setOdometerReading(req.odometerReading());
        i.setFuelLevelPercent(req.fuelLevelPercent());
        i.setExteriorCondition(req.exteriorCondition() != null ? req.exteriorCondition() : "GOOD");
        i.setInteriorCondition(req.interiorCondition() != null ? req.interiorCondition() : "GOOD");
        i.setHasDamage(req.hasDamage());
        i.setDamageDescription(req.damageDescription());
        i.setEstimatedDamageCost(req.estimatedDamageCost() != null ? req.estimatedDamageCost() : BigDecimal.ZERO);
        i.setExtraKmCount(Math.max(0, req.extraKmCount()));
        i.setNotes(req.notes());
        i = inspRepo.save(i);

        if (i.isHasDamage()) {
            MaintenanceRecord m = new MaintenanceRecord();
            m.setVehicleId(i.getVehicleId());
            m.setMaintenanceType("DAMAGE_REPAIR");
            m.setTitle("Damage reported on booking #" + i.getBookingId());
            m.setDescription(i.getDamageDescription());
            m.setCost(i.getEstimatedDamageCost());
            m.setServiceDate(LocalDate.now());
            m.setStatus("SCHEDULED");
            m.setReportedBy(actor.userId());
            m = maintRepo.save(m);
            publishVehicleMaintenance("maintenance.created", "MAINTENANCE_CREATED", m);
        }

        return ResponseEntity.status(HttpStatus.CREATED).body(ApiEnvelope.ok("Inspection recorded", i));
    }

    private void publishVehicleMaintenance(String routingKey, String eventType, MaintenanceRecord r) {
        try {
            kafkaTemplate.send(MaintenanceServiceApplication.MAINTENANCE_EVENTS_TOPIC, String.valueOf(r.getVehicleId()), Map.of(
                    "eventType", eventType,
                    "vehicleId", r.getVehicleId(),
                    "title", "Maintenance: " + r.getTitle(),
                    "message", "Vehicle #" + r.getVehicleId() + " maintenance status: " + r.getStatus(),
                    "referenceType", "MAINTENANCE",
                    "referenceId", String.valueOf(r.getId())
            ));
        } catch (Exception ex) {
            log.warn("Could not publish maintenance Kafka event: {}", ex.getMessage());
        }
    }
}
