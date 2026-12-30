package com.rentwheels.review.controller;

import com.rentwheels.review.entity.Review;
import com.rentwheels.review.repository.ReviewRepository;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ReviewControllerTest {
    @Test
    void computesAverageRatingForVehicle() {
        ReviewRepository repo = mock(ReviewRepository.class);
        Review r1 = new Review(); r1.setRating(5);
        Review r2 = new Review(); r2.setRating(4);
        when(repo.findByVehicleIdAndStatusOrderByCreatedAtDesc(1L, "PUBLISHED")).thenReturn(List.of(r1, r2));

        var resp = new ReviewController(repo).forVehicle(1L).getBody();
        assertThat(resp).isNotNull();
        assertThat(resp.data().averageRating()).isEqualTo(4.5);
        assertThat(resp.data().totalReviews()).isEqualTo(2);
    }
}
