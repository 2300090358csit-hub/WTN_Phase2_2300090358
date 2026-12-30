package com.rentwheels.booking.client;

import com.rentwheels.booking.dto.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.math.BigDecimal;

@FeignClient(name = "vehicle-service")
public interface VehicleClient {

    @GetMapping("/api/vehicles/{id}")
    ApiResponse<VehicleSummary> getVehicleById(@PathVariable("id") Long id);

    record CategoryRef(Long id, String name, String slug) {}
    record VehicleSummary(
            Long id, String name, String brand, String model, String registrationNumber,
            CategoryRef category, BigDecimal pricePerHour, BigDecimal pricePerDay,
            BigDecimal securityDeposit, int mileageLimitPerDay, BigDecimal extraKmCharge,
            String status
    ) {}
}
