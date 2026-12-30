package com.rentwheels.auth.service;

import com.rentwheels.auth.dto.AuthDtos.*;
import com.rentwheels.auth.dto.PageResponse;
import com.rentwheels.auth.entity.PasswordResetToken;
import com.rentwheels.auth.entity.RefreshToken;
import com.rentwheels.auth.entity.Role;
import com.rentwheels.auth.entity.User;
import com.rentwheels.auth.exception.AppException;
import com.rentwheels.auth.repository.PasswordResetTokenRepository;
import com.rentwheels.auth.repository.RefreshTokenRepository;
import com.rentwheels.auth.repository.RoleRepository;
import com.rentwheels.auth.repository.UserRepository;
import com.rentwheels.auth.security.JwtService;
import com.rentwheels.auth.security.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;

@Service
public class AuthService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;

    public AuthService(UserRepository userRepository,
                       RoleRepository roleRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordResetTokenRepository passwordResetTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req, String ipAddress) {
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new AppException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        Role customerRole = roleRepository.findByName("CUSTOMER")
                .orElseThrow(() -> new AppException(HttpStatus.INTERNAL_SERVER_ERROR, "CUSTOMER role missing"));

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPhone(req.phone());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(customerRole);
        user.setActive(true);
        user = userRepository.save(user);

        auditLogService.log(user.getId(), user.getEmail(), "CUSTOMER",
                "REGISTER", "USER", String.valueOf(user.getId()),
                "Customer registered", ipAddress);

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest req, String ipAddress) {
        User user = userRepository.findByEmailIgnoreCase(req.email().trim())
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        if (!user.isActive()) {
            throw new AppException(HttpStatus.FORBIDDEN, "Account is deactivated. Contact administrator.");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new AppException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        auditLogService.log(user.getId(), user.getEmail(), user.getRole().getName(),
                "LOGIN", "USER", String.valueOf(user.getId()),
                "User signed in", ipAddress);

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest req) {
        String rawToken = req.refreshToken();
        String hash = sha256Hex(rawToken);

        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new AppException(HttpStatus.UNAUTHORIZED, "Invalid refresh token"));

        if (stored.isRevoked()) {
            // Token reuse detected — revoke all active sessions for this user.
            refreshTokenRepository.revokeAllActiveByUserId(stored.getUser().getId());
            throw new AppException(HttpStatus.UNAUTHORIZED, "Refresh token reuse detected. Please log in again.");
        }

        if (stored.getExpiresAt().isBefore(Instant.now())) {
            stored.setRevoked(true);
            refreshTokenRepository.save(stored);
            throw new AppException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        User user = stored.getUser();
        if (!user.isActive()) {
            throw new AppException(HttpStatus.FORBIDDEN, "Account is deactivated");
        }

        String newRawRefresh = generateOpaqueToken();
        String newHash = sha256Hex(newRawRefresh);

        stored.setRevoked(true);
        stored.setReplacedByHash(newHash);
        refreshTokenRepository.save(stored);

        RefreshToken next = new RefreshToken();
        next.setUser(user);
        next.setTokenHash(newHash);
        next.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        refreshTokenRepository.save(next);

        String accessToken = jwtService.generateAccessToken(user);
        return new AuthResponse(accessToken, newRawRefresh, "Bearer", jwtService.getAccessExpirationMs(), toDto(user));
    }

    @Transactional
    public void logout(LogoutRequest req, UserPrincipal principal, String ipAddress) {
        if (req != null && req.refreshToken() != null && !req.refreshToken().isBlank()) {
            refreshTokenRepository.findByTokenHash(sha256Hex(req.refreshToken()))
                    .ifPresent(token -> {
                        token.setRevoked(true);
                        refreshTokenRepository.save(token);
                    });
        } else if (principal != null) {
            refreshTokenRepository.revokeAllActiveByUserId(principal.userId());
        }
        if (principal != null) {
            auditLogService.log(principal.userId(), principal.email(), principal.role(),
                    "LOGOUT", "USER", String.valueOf(principal.userId()),
                    "User logged out", ipAddress);
        }
    }

    @Transactional
    public Map<String, String> forgotPassword(ForgotPasswordRequest req) {
        var userOpt = userRepository.findByEmailIgnoreCase(req.email().trim());
        if (userOpt.isEmpty()) {
            return Map.of("message", "If an account exists for that email, a reset token has been generated.");
        }
        String raw = generateOpaqueToken();
        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(userOpt.get());
        resetToken.setTokenHash(sha256Hex(raw));
        resetToken.setExpiresAt(Instant.now().plusSeconds(1800));
        passwordResetTokenRepository.save(resetToken);
        return Map.of(
                "message", "Password reset token generated (valid for 30 minutes).",
                "resetToken", raw
        );
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(sha256Hex(req.token()))
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, "Invalid reset token"));
        if (token.isUsed() || token.getExpiresAt().isBefore(Instant.now())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Reset token is expired or already used");
        }
        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        userRepository.save(user);

        token.setUsed(true);
        passwordResetTokenRepository.save(token);
        refreshTokenRepository.revokeAllActiveByUserId(user.getId());
    }

    public UserDto getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "User not found"));
        return toDto(user);
    }

    public PageResponse<UserDto> listUsers(String role, Pageable pageable) {
        Page<User> page = (role != null && !role.isBlank())
                ? userRepository.findByRoleName(role.toUpperCase(), pageable)
                : userRepository.findAll(pageable);
        return PageResponse.from(page.map(this::toDto));
    }

    @Transactional
    public UserDto createStaffAccount(CreateStaffRequest req, UserPrincipal actor, String ipAddress) {
        String targetRole = req.role().trim().toUpperCase();
        if (!targetRole.equals("STAFF") && !targetRole.equals("ADMIN")) {
            throw new AppException(HttpStatus.BAD_REQUEST, "Role must be STAFF or ADMIN");
        }
        if (userRepository.existsByEmailIgnoreCase(req.email().trim())) {
            throw new AppException(HttpStatus.CONFLICT, "Email already registered");
        }
        Role role = roleRepository.findByName(targetRole)
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, "Invalid role"));

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(req.email().trim().toLowerCase());
        user.setPhone(req.phone());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(role);
        user.setActive(true);
        user.setEmailVerified(true);
        user = userRepository.save(user);

        auditLogService.log(actor.userId(), actor.email(), actor.role(),
                "CREATE_" + targetRole, "USER", String.valueOf(user.getId()),
                "Created account for " + user.getEmail(), ipAddress);

        return toDto(user);
    }

    @Transactional
    public UserDto updateUserStatus(Long userId, boolean active, UserPrincipal actor, String ipAddress) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "User not found"));
        user.setActive(active);
        user = userRepository.save(user);
        if (!active) {
            refreshTokenRepository.revokeAllActiveByUserId(userId);
        }
        auditLogService.log(actor.userId(), actor.email(), actor.role(),
                active ? "ACTIVATE_USER" : "DEACTIVATE_USER",
                "USER", String.valueOf(userId),
                "Updated active status to " + active, ipAddress);
        return toDto(user);
    }

    public Map<String, Long> getUserCounts() {
        return Map.of(
                "totalUsers", userRepository.count(),
                "totalCustomers", userRepository.countByRoleName("CUSTOMER"),
                "totalStaff", userRepository.countByRoleName("STAFF"),
                "totalAdmins", userRepository.countByRoleName("ADMIN")
        );
    }

    private AuthResponse issueTokens(User user) {
        String accessToken = jwtService.generateAccessToken(user);
        String rawRefresh = generateOpaqueToken();

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(sha256Hex(rawRefresh));
        refreshToken.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        refreshTokenRepository.save(refreshToken);

        return new AuthResponse(accessToken, rawRefresh, "Bearer", jwtService.getAccessExpirationMs(), toDto(user));
    }

    private UserDto toDto(User u) {
        return new UserDto(
                u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                u.getRole().getName(), u.isActive(), u.isEmailVerified(), u.getCreatedAt()
        );
    }

    private String generateOpaqueToken() {
        byte[] bytes = new byte[48];
        SECURE_RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }
}
