package com.rentwheels.review.controller;

import com.rentwheels.review.entity.Review;
import com.rentwheels.review.repository.ReviewRepository;
import com.rentwheels.review.security.SecurityConfig.UserPrincipal;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    public record ApiEnvelope<T>(boolean success, String message, T data, Instant timestamp) {
        static <T> ApiEnvelope<T> ok(T data) { return new ApiEnvelope<>(true, "Success", data, Instant.now()); }
        static <T> ApiEnvelope<T> ok(String m, T data) { return new ApiEnvelope<>(true, m, data, Instant.now()); }
    }
    public record CreateReviewRequest(@NotNull Long bookingId, @NotNull Long vehicleId, @Min(1) @Max(5) int rating, String title, String comment) {}
    public record ModerateRequest(@NotBlank String status, String adminReply) {}
    public record VehicleReviewsResponse(double averageRating, int totalReviews, List<Review> reviews) {}

    private final ReviewRepository repo;

    public ReviewController(ReviewRepository repo) { this.repo = repo; }

    @GetMapping("/vehicle/{vehicleId}")
    public ResponseEntity<ApiEnvelope<VehicleReviewsResponse>> forVehicle(@PathVariable Long vehicleId) {
        List<Review> list = repo.findByVehicleIdAndStatusOrderByCreatedAtDesc(vehicleId, "PUBLISHED");
        double avg = list.isEmpty() ? 0.0 : list.stream().mapToInt(Review::getRating).average().orElse(0.0);
        return ResponseEntity.ok(ApiEnvelope.ok(new VehicleReviewsResponse(Math.round(avg * 10.0) / 10.0, list.size(), list)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiEnvelope<List<Review>>> myReviews(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiEnvelope.ok(repo.findByCustomerIdOrderByCreatedAtDesc(principal.userId())));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<ApiEnvelope<Review>> create(@Valid @RequestBody CreateReviewRequest req, @AuthenticationPrincipal UserPrincipal principal) {
        if (repo.existsByBookingId(req.bookingId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already reviewed this booking");
        }
        Review r = new Review();
        r.setBookingId(req.bookingId());
        r.setVehicleId(req.vehicleId());
        r.setCustomerId(principal.userId());
        r.setCustomerName(principal.fullName() != null ? principal.fullName() : principal.email());
        r.setRating(req.rating());
        r.setTitle(req.title());
        r.setComment(req.comment());
        r.setStatus("PUBLISHED");
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiEnvelope.ok("Review submitted", repo.save(r)));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiEnvelope<Map<String, Object>>> all(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<Review> p = repo.findAllByOrderByCreatedAtDesc(PageRequest.of(page, Math.min(size, 100)));
        return ResponseEntity.ok(ApiEnvelope.ok(Map.of(
                "content", p.getContent(), "page", p.getNumber(), "size", p.getSize(),
                "totalElements", p.getTotalElements(), "totalPages", p.getTotalPages(), "last", p.isLast())));
    }

    @PatchMapping("/{id}/moderate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiEnvelope<Review>> moderate(@PathVariable Long id, @Valid @RequestBody ModerateRequest req) {
        Review r = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
        r.setStatus(req.status().trim().toUpperCase());
        if (req.adminReply() != null) r.setAdminReply(req.adminReply());
        return ResponseEntity.ok(ApiEnvelope.ok("Review moderated", repo.save(r)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiEnvelope<Void>> delete(@PathVariable Long id, @AuthenticationPrincipal UserPrincipal principal) {
        Review r = repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Review not found"));
        if (!"ADMIN".equals(principal.role()) && !principal.userId().equals(r.getCustomerId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Forbidden");
        }
        repo.delete(r);
        return ResponseEntity.ok(ApiEnvelope.ok("Review deleted", null));
    }
}
