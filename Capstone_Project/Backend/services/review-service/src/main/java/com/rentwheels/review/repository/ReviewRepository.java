package com.rentwheels.review.repository;

import com.rentwheels.review.entity.Review;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findByVehicleIdAndStatusOrderByCreatedAtDesc(Long vehicleId, String status);
    List<Review> findByCustomerIdOrderByCreatedAtDesc(Long customerId);
    Page<Review> findAllByOrderByCreatedAtDesc(Pageable pageable);
    boolean existsByBookingId(Long bookingId);
}
