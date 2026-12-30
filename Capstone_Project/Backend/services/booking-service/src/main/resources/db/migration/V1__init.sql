CREATE TABLE vehicle_booking_locks (
    vehicle_id BIGINT PRIMARY KEY,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE coupons (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    code VARCHAR(40) NOT NULL UNIQUE,
    description VARCHAR(255),
    discount_type VARCHAR(20) NOT NULL,
    discount_value DECIMAL(10, 2) NOT NULL,
    min_order_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    max_discount_amount DECIMAL(10, 2),
    valid_from DATETIME NOT NULL,
    valid_to DATETIME NOT NULL,
    usage_limit INT NOT NULL DEFAULT 1000,
    used_count INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE pricing_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    category_id BIGINT,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    multiplier DECIMAL(5, 2) NOT NULL DEFAULT 1.00,
    weekend_only BOOLEAN NOT NULL DEFAULT FALSE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE bookings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_code VARCHAR(32) NOT NULL UNIQUE,
    customer_id BIGINT NOT NULL,
    customer_name VARCHAR(120) NOT NULL,
    customer_email VARCHAR(160) NOT NULL,
    vehicle_id BIGINT NOT NULL,
    vehicle_name VARCHAR(140) NOT NULL,
    vehicle_registration VARCHAR(40) NOT NULL,
    pickup_location_id BIGINT NOT NULL,
    return_location_id BIGINT NOT NULL,
    pickup_date_time DATETIME NOT NULL,
    return_date_time DATETIME NOT NULL,
    actual_pickup_time DATETIME,
    actual_return_time DATETIME,
    assigned_staff_id BIGINT,
    status VARCHAR(32) NOT NULL,
    base_amount DECIMAL(10, 2) NOT NULL,
    seasonal_adjustment DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    coupon_code VARCHAR(40),
    discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    tax_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    security_deposit DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    late_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    extra_km_charge DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    fuel_charge DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    damage_charge DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    cancellation_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(10, 2) NOT NULL,
    final_settlement_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    notes TEXT,
    cancellation_reason VARCHAR(500),
    expires_at DATETIME,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_booking_vehicle_window (vehicle_id, status, pickup_date_time, return_date_time),
    INDEX idx_booking_customer (customer_id),
    INDEX idx_booking_staff (assigned_staff_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE booking_status_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL,
    previous_status VARCHAR(32),
    new_status VARCHAR(32) NOT NULL,
    changed_by_id BIGINT,
    changed_by_role VARCHAR(32),
    reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_bsh_booking FOREIGN KEY (booking_id) REFERENCES bookings(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO coupons (code, description, discount_type, discount_value, min_order_amount, max_discount_amount, valid_from, valid_to, usage_limit) VALUES
    ('WELCOME10', '10% off your first rental booking', 'PERCENTAGE', 10.00, 500.00, 1000.00, '2025-01-01 00:00:00', '2028-12-31 23:59:59', 5000),
    ('WEEKEND15', '15% off on weekend getaway rentals', 'PERCENTAGE', 15.00, 1500.00, 2000.00, '2025-01-01 00:00:00', '2028-12-31 23:59:59', 2000),
    ('FLAT500', 'Flat ₹500 off on bookings above ₹2,500', 'FIXED', 500.00, 2500.00, 500.00, '2025-01-01 00:00:00', '2028-12-31 23:59:59', 2000);

INSERT INTO pricing_rules (name, category_id, start_date, end_date, multiplier, weekend_only, active) VALUES
    ('Weekend Peak Demand', NULL, '2025-01-01', '2028-12-31', 1.10, TRUE, TRUE);
