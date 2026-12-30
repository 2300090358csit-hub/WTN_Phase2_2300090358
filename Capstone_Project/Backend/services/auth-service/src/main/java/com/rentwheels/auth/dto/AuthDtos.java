package com.rentwheels.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public final class AuthDtos {
    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @Size(max = 24) String phone,
            @NotBlank @Size(min = 8, max = 100) String password
    ) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record LogoutRequest(String refreshToken) {}

    public record ForgotPasswordRequest(@NotBlank @Email String email) {}

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 8, max = 100) String newPassword
    ) {}

    public record CreateStaffRequest(
            @NotBlank @Size(min = 2, max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @Size(max = 24) String phone,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotBlank String role
    ) {}

    public record UpdateUserStatusRequest(boolean active) {}

    public record UserDto(
            Long id,
            String fullName,
            String email,
            String phone,
            String role,
            boolean active,
            boolean emailVerified,
            Instant createdAt
    ) {}

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            String tokenType,
            long expiresInMs,
            UserDto user
    ) {}

    public record AuditLogDto(
            Long id,
            Long actorUserId,
            String actorEmail,
            String actorRole,
            String action,
            String resourceType,
            String resourceId,
            String details,
            String ipAddress,
            Instant createdAt
    ) {}
}
