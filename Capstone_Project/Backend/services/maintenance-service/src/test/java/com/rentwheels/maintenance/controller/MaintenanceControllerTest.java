package com.rentwheels.maintenance.controller;

import com.rentwheels.maintenance.entity.Inspection;
import com.rentwheels.maintenance.entity.MaintenanceRecord;
import com.rentwheels.maintenance.repository.InspectionRepository;
import com.rentwheels.maintenance.repository.MaintenanceRepository;
import com.rentwheels.maintenance.security.SecurityConfig.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import java.math.BigDecimal;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MaintenanceControllerTest {
    @Test
    void damagedInspectionAutoCreatesMaintenanceRecord() {
        MaintenanceRepository maintRepo = mock(MaintenanceRepository.class);
        InspectionRepository inspRepo = mock(InspectionRepository.class);
        when(inspRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(maintRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        @SuppressWarnings("unchecked")
        KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
        var ctrl = new MaintenanceController(maintRepo, inspRepo, kafka);
        ctrl.createInspection(new MaintenanceController.InspectionRequest(
                12L, 3L, "RETURN", 15000, 60, "DAMAGED", "GOOD",
                true, "Scratched bumper", new BigDecimal("2500"), 15, "Check paint"),
                new UserPrincipal(2L, "staff@rentwheels.com", "STAFF", "Staff"));

        verify(maintRepo).save(any(MaintenanceRecord.class));
        verify(inspRepo).save(any(Inspection.class));
    }
}
