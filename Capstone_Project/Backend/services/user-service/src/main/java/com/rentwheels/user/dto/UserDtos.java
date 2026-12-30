package com.rentwheels.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.time.LocalDate;

public final class UserDtos {
    private UserDtos() {}

    public record UpdateCustomerProfileRequest(
            String fullName,
            String phone,
            LocalDate dateOfBirth,
            String address,
            String city,
            String state,
            String postalCode,
            String emergencyContactName,
            String emergencyContactPhone,
            String licenceNumber,
            LocalDate licenceExpiry,
            String avatarUrl
    ) {}

    public record CustomerProfileDto(
            Long id, Long userId, String fullName, String email, String phone,
            LocalDate dateOfBirth, String address, String city, String state, String postalCode,
            String emergencyContactName, String emergencyContactPhone,
            String licenceNumber, LocalDate licenceExpiry, String verificationStatus,
            String avatarUrl, Instant createdAt, Instant updatedAt
    ) {}

    public record StaffProfileRequest(
            @NotNull Long userId,
            @NotBlank String employeeCode,
            @NotBlank String fullName,
            @NotBlank String email,
            String phone,
            Long assignedLocationId,
            String department,
            String designation,
            boolean active
    ) {}

    public record StaffProfileDto(
            Long id, Long userId, String employeeCode, String fullName, String email,
            String phone, Long assignedLocationId, String department, String designation,
            boolean active, Instant createdAt
    ) {}

    public record DocumentDto(
            Long id, Long userId, String documentType, String documentNumber,
            String fileName, String contentType, long fileSize,
            String verificationStatus, String rejectionReason,
            Long verifiedBy, Instant verifiedAt, Instant createdAt
    ) {}

    public record VerifyDocumentRequest(@NotBlank String status, String rejectionReason) {}
}
