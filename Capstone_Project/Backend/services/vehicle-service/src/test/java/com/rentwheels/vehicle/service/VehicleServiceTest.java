package com.rentwheels.vehicle.service;

import com.rentwheels.vehicle.dto.VehicleDtos.UpdateStatusRequest;
import com.rentwheels.vehicle.entity.Location;
import com.rentwheels.vehicle.entity.Vehicle;
import com.rentwheels.vehicle.entity.VehicleCategory;
import com.rentwheels.vehicle.exception.AppException;
import com.rentwheels.vehicle.repository.CategoryRepository;
import com.rentwheels.vehicle.repository.LocationRepository;
import com.rentwheels.vehicle.repository.VehicleRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class VehicleServiceTest {

    @Test
    void updateStatusRejectsInvalidStatus() {
        VehicleService service = new VehicleService(
                mock(VehicleRepository.class), mock(CategoryRepository.class),
                mock(LocationRepository.class), "./target/test-veh");

        assertThatThrownBy(() -> service.updateStatus(1L, new UpdateStatusRequest("FLYING", null)))
                .isInstanceOf(AppException.class);
    }

    @Test
    void updateStatusUpdatesOdometerWhenGreater() {
        VehicleRepository repo = mock(VehicleRepository.class);
        Vehicle v = new Vehicle();
        v.setName("Swift");
        v.setBrand("Maruti");
        v.setModel("Swift");
        v.setRegistrationNumber("KA01");
        v.setCategory(new VehicleCategory());
        v.setLocation(new Location());
        v.setFuelType("PETROL");
        v.setTransmission("AUTOMATIC");
        v.setPricePerHour(BigDecimal.TEN);
        v.setPricePerDay(BigDecimal.TEN);
        v.setOdometerKm(1000);

        when(repo.findById(1L)).thenReturn(Optional.of(v));
        when(repo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        VehicleService service = new VehicleService(repo, mock(CategoryRepository.class), mock(LocationRepository.class), "./target/test-veh");
        var res = service.updateStatus(1L, new UpdateStatusRequest("RENTED", 1250));

        assertThat(res.status()).isEqualTo("RENTED");
        assertThat(res.odometerKm()).isEqualTo(1250);
    }
}
