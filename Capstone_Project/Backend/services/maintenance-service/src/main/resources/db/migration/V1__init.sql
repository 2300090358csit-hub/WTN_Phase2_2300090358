CREATE TABLE maintenance_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    vehicle_name VARCHAR(140),
    maintenance_type VARCHAR(40) NOT NULL,
    title VARCHAR(160) NOT NULL,
    description TEXT,
    cost DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    service_date DATE NOT NULL,
    next_service_date DATE,
    vendor_name VARCHAR(140),
    status VARCHAR(32) NOT NULL DEFAULT 'SCHEDULED',
    reported_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_maint_vehicle (vehicle_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE inspections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    inspection_type VARCHAR(24) NOT NULL,
    inspector_id BIGINT NOT NULL,
    inspector_name VARCHAR(120),
    odometer_reading INT NOT NULL,
    fuel_level_percent INT NOT NULL,
    exterior_condition VARCHAR(40) NOT NULL DEFAULT 'GOOD',
    interior_condition VARCHAR(40) NOT NULL DEFAULT 'GOOD',
    has_damage BOOLEAN NOT NULL DEFAULT FALSE,
    damage_description TEXT,
    estimated_damage_cost DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    extra_km_count INT NOT NULL DEFAULT 0,
    notes TEXT,
    inspected_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_insp_booking (booking_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
