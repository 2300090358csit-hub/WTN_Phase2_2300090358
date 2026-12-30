package com.rentwheels.notification.controller;

import com.rentwheels.notification.entity.Notification;
import com.rentwheels.notification.repository.NotificationRepository;
import com.rentwheels.notification.security.SecurityConfig.UserPrincipal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    public record ApiEnvelope<T>(boolean success, String message, T data, Instant timestamp) {
        static <T> ApiEnvelope<T> ok(T data) { return new ApiEnvelope<>(true, "Success", data, Instant.now()); }
    }
    public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages, boolean last) {}

    private final NotificationRepository repo;

    public NotificationController(NotificationRepository repo) {
        this.repo = repo;
    }

    @GetMapping("/me")
    public ResponseEntity<ApiEnvelope<PageDto<Notification>>> myNotifications(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Notification> p = repo.findByUserIdOrderByCreatedAtDesc(principal.userId(), PageRequest.of(page, Math.min(size, 100)));
        return ResponseEntity.ok(ApiEnvelope.ok(new PageDto<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages(), p.isLast())));
    }

    @GetMapping("/me/unread-count")
    public ResponseEntity<ApiEnvelope<Map<String, Long>>> unreadCount(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiEnvelope.ok(Map.of("unreadCount", repo.countByUserIdAndReadFalse(principal.userId()))));
    }

    @PatchMapping("/{id}/read")
    @Transactional
    public ResponseEntity<ApiEnvelope<Notification>> markRead(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        Notification n = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!principal.userId().equals(n.getUserId()) && !"ADMIN".equals(principal.role())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
        }
        n.setRead(true);
        return ResponseEntity.ok(ApiEnvelope.ok(repo.save(n)));
    }

    @PatchMapping("/me/read-all")
    @Transactional
    public ResponseEntity<ApiEnvelope<Map<String, Integer>>> markAllRead(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiEnvelope.ok(Map.of("updated", repo.markAllRead(principal.userId()))));
    }
}
