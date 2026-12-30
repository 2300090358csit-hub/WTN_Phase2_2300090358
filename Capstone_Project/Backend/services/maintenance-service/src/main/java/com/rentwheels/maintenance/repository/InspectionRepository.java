package com.rentwheels.maintenance.repository;

import com.rentwheels.maintenance.entity.Inspection;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InspectionRepository extends JpaRepository<Inspection, Long> {
    List<Inspection> findByBookingIdOrderByInspectedAtAsc(Long bookingId);
    List<Inspection> findAllByOrderByInspectedAtDesc();
}
