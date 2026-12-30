package com.rentwheels.vehicle.repository;

import com.rentwheels.vehicle.entity.VehicleCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface CategoryRepository extends JpaRepository<VehicleCategory, Long> {
    List<VehicleCategory> findByActiveTrueOrderByNameAsc();
    boolean existsBySlug(String slug);
}
