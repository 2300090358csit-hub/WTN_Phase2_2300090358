package com.rentwheels.vehicle.config;

import com.rentwheels.vehicle.entity.Vehicle;
import com.rentwheels.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class VehicleEventListenerTest {

    @Test
    void updatesVehicleStatusOnKafkaBookingConfirmedAndMaintenance() {
        VehicleRepository repo = mock(VehicleRepository.class);
        Vehicle v = new Vehicle();
        v.setStatus("AVAILABLE");
        when(repo.findById(5L)).thenReturn(Optional.of(v));

        var listener = new KafkaConfig.VehicleEventListener(repo);
        listener.onEvent(Map.of("eventType", "BOOKING_CONFIRMED", "vehicleId", 5L));
        assertThat(v.getStatus()).isEqualTo("RESERVED");

        listener.onEvent(Map.of("eventType", "MAINTENANCE_CREATED", "vehicleId", 5L));
        assertThat(v.getStatus()).isEqualTo("UNDER_MAINTENANCE");

        listener.onEvent(Map.of("eventType", "MAINTENANCE_COMPLETED", "vehicleId", 5L));
        assertThat(v.getStatus()).isEqualTo("AVAILABLE");

        verify(repo, times(3)).save(v);
    }
}
