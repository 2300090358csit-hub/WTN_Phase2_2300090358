package com.rentwheels.auth.service;

import com.rentwheels.auth.dto.AuthDtos.LoginRequest;
import com.rentwheels.auth.dto.AuthDtos.RefreshRequest;
import com.rentwheels.auth.dto.AuthDtos.RegisterRequest;
import com.rentwheels.auth.entity.RefreshToken;
import com.rentwheels.auth.entity.Role;
import com.rentwheels.auth.entity.User;
import com.rentwheels.auth.exception.AppException;
import com.rentwheels.auth.repository.PasswordResetTokenRepository;
import com.rentwheels.auth.repository.RefreshTokenRepository;
import com.rentwheels.auth.repository.RoleRepository;
import com.rentwheels.auth.repository.UserRepository;
import com.rentwheels.auth.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthServiceTest {

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private RefreshTokenRepository refreshTokenRepository;
    private PasswordResetTokenRepository passwordResetTokenRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private AuditLogService auditLogService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        refreshTokenRepository = mock(RefreshTokenRepository.class);
        passwordResetTokenRepository = mock(PasswordResetTokenRepository.class);
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("test_secret_key_for_rentwheels_auth_service_2026_very_long", 900000, 604800000);
        auditLogService = mock(AuditLogService.class);
        authService = new AuthService(userRepository, roleRepository, refreshTokenRepository,
                passwordResetTokenRepository, passwordEncoder, jwtService, auditLogService);
    }

    @Test
    void registerCreatesCustomerAndIssuesTokens() {
        Role role = new Role("CUSTOMER", "Customer");
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(roleRepository.findByName("CUSTOMER")).thenReturn(Optional.of(role));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });

        var response = authService.register(new RegisterRequest("Alice", "alice@example.com", "9999999999", "Password@123"), "127.0.0.1");

        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.user().role()).isEqualTo("CUSTOMER");
        verify(refreshTokenRepository).save(any(RefreshToken.class));
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("dup@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Dup", "dup@example.com", null, "Password@123"), "127.0.0.1"))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.CONFLICT);
    }

    @Test
    void loginRejectsWrongPassword() {
        User user = new User();
        user.setId(2L);
        user.setEmail("bob@example.com");
        user.setPasswordHash(passwordEncoder.encode("Correct@123"));
        user.setRole(new Role("CUSTOMER", "Customer"));
        user.setActive(true);

        when(userRepository.findByEmailIgnoreCase("bob@example.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest("bob@example.com", "Wrong@123"), "127.0.0.1"))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.UNAUTHORIZED);
    }

    @Test
    void refreshDetectsRevokedTokenReuse() {
        User user = new User();
        user.setId(7L);
        user.setEmail("eve@example.com");
        user.setRole(new Role("CUSTOMER", "Customer"));
        user.setActive(true);

        RefreshToken revoked = new RefreshToken();
        revoked.setUser(user);
        revoked.setRevoked(true);
        revoked.setExpiresAt(Instant.now().plusSeconds(3600));

        when(refreshTokenRepository.findByTokenHash(AuthService.sha256Hex("old-token"))).thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> authService.refresh(new RefreshRequest("old-token")))
                .isInstanceOf(AppException.class)
                .hasFieldOrPropertyWithValue("status", HttpStatus.UNAUTHORIZED);

        verify(refreshTokenRepository).revokeAllActiveByUserId(7L);
    }
}
