package com.rentwheels.maintenance.repository;

import com.rentwheels.maintenance.entity.MaintenanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;

public interface MaintenanceRepository extends JpaRepository<MaintenanceRecord, Long> {
    List<MaintenanceRecord> findAllByOrderByServiceDateDesc();
    List<MaintenanceRecord> findByVehicleIdOrderByServiceDateDesc(Long vehicleId);
    long countByStatusIn(List<String> statuses);

    @Query("SELECT COALESCE(SUM(m.cost), 0) FROM MaintenanceRecord m WHERE m.status <> 'CANCELLED'")
    BigDecimal sumMaintenanceCost();
}
