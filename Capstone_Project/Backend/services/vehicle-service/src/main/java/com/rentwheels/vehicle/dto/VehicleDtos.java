package com.rentwheels.vehicle.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class VehicleDtos {
    private VehicleDtos() {}

    public record CategoryRequest(@NotBlank String name, String slug, String description, String icon, Boolean active) {}
    public record CategoryDto(Long id, String name, String slug, String description, String icon, boolean active) {}

    public record LocationRequest(
            @NotBlank String name, @NotBlank String city, @NotBlank String state,
            @NotBlank String address, String postalCode, BigDecimal latitude, BigDecimal longitude,
            String phone, String openingHours, Boolean active) {}
    public record LocationDto(
            Long id, String name, String city, String state, String address, String postalCode,
            BigDecimal latitude, BigDecimal longitude, String phone, String openingHours, boolean active) {}

    public record ImageDto(Long id, String imageUrl, String altText, boolean isPrimary, int displayOrder) {}
    public record AddImageUrlRequest(@NotBlank String imageUrl, String altText, boolean isPrimary) {}

    public record VehicleRequest(
            @NotBlank String name,
            @NotBlank String brand,
            @NotBlank String model,
            @NotBlank String registrationNumber,
            @NotNull Long categoryId,
            @NotNull Long locationId,
            @NotBlank String fuelType,
            @NotBlank String transmission,
            @Min(1) @Max(20) int seatingCapacity,
            @Min(2000) @Max(2030) int modelYear,
            String description,
            @NotNull @DecimalMin("1.00") BigDecimal pricePerHour,
            @NotNull @DecimalMin("1.00") BigDecimal pricePerDay,
            @NotNull @DecimalMin("0.00") BigDecimal securityDeposit,
            @Min(10) int mileageLimitPerDay,
            @NotNull @DecimalMin("0.00") BigDecimal extraKmCharge,
            @Min(0) int odometerKm,
            String status,
            boolean featured,
            List<String> imageUrls
    ) {}

    public record UpdateStatusRequest(@NotBlank String status, Integer odometerKm) {}

    public record VehicleDto(
            Long id, String name, String brand, String model, String registrationNumber,
            CategoryDto category, LocationDto location, String fuelType, String transmission,
            int seatingCapacity, int modelYear, String description,
            BigDecimal pricePerHour, BigDecimal pricePerDay, BigDecimal securityDeposit,
            int mileageLimitPerDay, BigDecimal extraKmCharge, int odometerKm,
            String status, boolean featured, List<ImageDto> images,
            Instant createdAt, Instant updatedAt
    ) {}
}
