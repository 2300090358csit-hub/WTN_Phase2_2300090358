package com.rentwheels.vehicle.repository;

import com.rentwheels.vehicle.entity.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import java.util.List;

public interface VehicleRepository extends JpaRepository<Vehicle, Long>, JpaSpecificationExecutor<Vehicle> {
    boolean existsByRegistrationNumberIgnoreCase(String registrationNumber);
    List<Vehicle> findTop8ByFeaturedTrueAndStatusNotOrderByCreatedAtDesc(String excludedStatus);
    long countByStatus(String status);
    long countByStatusNot(String status);
}
