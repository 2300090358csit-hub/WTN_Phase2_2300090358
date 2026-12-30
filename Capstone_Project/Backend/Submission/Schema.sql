USE auth_db;
CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(32) NOT NULL UNIQUE,
    description VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE,
    phone VARCHAR(24),
    password_hash VARCHAR(255) NOT NULL,
    role_id BIGINT NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id),
    INDEX idx_users_email (email),
    INDEX idx_users_role (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE refresh_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    revoked BOOLEAN NOT NULL DEFAULT FALSE,
    replaced_by_hash VARCHAR(128),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_refresh_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_refresh_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE password_reset_tokens (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token_hash VARCHAR(128) NOT NULL UNIQUE,
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reset_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    actor_user_id BIGINT,
    actor_email VARCHAR(160),
    actor_role VARCHAR(32),
    action VARCHAR(80) NOT NULL,
    resource_type VARCHAR(80),
    resource_id VARCHAR(80),
    details TEXT,
    ip_address VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_audit_actor (actor_user_id),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO roles (name, description) VALUES
    ('CUSTOMER', 'Vehicle rental customer'),
    ('ADMIN', 'System administrator with full privileges'),
    ('STAFF', 'Fleet operations and inspection staff');

USE booking_db;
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

USE maintenance_db;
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

USE notification_db;
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    recipient_email VARCHAR(160),
    channel VARCHAR(24) NOT NULL DEFAULT 'IN_APP',
    event_type VARCHAR(64) NOT NULL,
    title VARCHAR(180) NOT NULL,
    message TEXT NOT NULL,
    reference_type VARCHAR(48),
    reference_id VARCHAR(64),
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    email_sent BOOLEAN NOT NULL DEFAULT FALSE,
    email_error VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_notif_user (user_id, is_read, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

USE payment_db;
CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    payment_reference VARCHAR(48) NOT NULL UNIQUE,
    booking_id BIGINT NOT NULL,
    booking_code VARCHAR(32) NOT NULL,
    customer_id BIGINT NOT NULL,
    customer_name VARCHAR(120),
    customer_email VARCHAR(160),
    idempotency_key VARCHAR(100) NOT NULL UNIQUE,
    provider VARCHAR(24) NOT NULL,
    provider_order_id VARCHAR(80) NOT NULL UNIQUE,
    provider_payment_id VARCHAR(80),
    provider_signature VARCHAR(255),
    amount DECIMAL(10, 2) NOT NULL,
    currency VARCHAR(10) NOT NULL DEFAULT 'INR',
    payment_method VARCHAR(40),
    status VARCHAR(32) NOT NULL,
    failure_reason VARCHAR(500),
    paid_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_payments_booking (booking_id),
    INDEX idx_payments_customer (customer_id),
    INDEX idx_payments_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE refunds (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    refund_reference VARCHAR(48) NOT NULL UNIQUE,
    payment_id BIGINT NOT NULL,
    booking_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    reason VARCHAR(500),
    status VARCHAR(24) NOT NULL,
    processed_by BIGINT,
    processed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_refund_payment FOREIGN KEY (payment_id) REFERENCES payments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE invoices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_number VARCHAR(48) NOT NULL UNIQUE,
    booking_id BIGINT NOT NULL,
    booking_code VARCHAR(32) NOT NULL,
    vehicle_name VARCHAR(140),
    customer_name VARCHAR(120),
    customer_email VARCHAR(160),
    payment_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    subtotal DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    tax_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    deposit_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    extra_charges DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    total_amount DECIMAL(10, 2) NOT NULL,
    issued_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_invoice_payment FOREIGN KEY (payment_id) REFERENCES payments(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

USE review_db;
CREATE TABLE reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_id BIGINT NOT NULL UNIQUE,
    vehicle_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    customer_name VARCHAR(120) NOT NULL,
    rating INT NOT NULL,
    title VARCHAR(140),
    comment TEXT,
    status VARCHAR(24) NOT NULL DEFAULT 'PUBLISHED',
    admin_reply VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_review_vehicle (vehicle_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO reviews (booking_id, vehicle_id, customer_id, customer_name, rating, title, comment, status) VALUES
    (9001, 1, 3, 'Priya Sharma', 5, 'Smooth city ride!', 'Spotless Maruti Swift, quick pickup at Indiranagar hub, and super easy digital return.', 'PUBLISHED'),
    (9002, 5, 3, 'Rohan Verma', 5, 'Perfect weekend SUV', 'Took the Creta to Coorg. Fuel efficient, great AC, and zero hassles throughout.', 'PUBLISHED'),
    (9003, 9, 3, 'Ananya Nair', 4, 'Classic touring experience', 'Loved the Royal Enfield Classic 350! Well-maintained brakes and tyres.', 'PUBLISHED');

USE user_db;
CREATE TABLE customer_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    phone VARCHAR(24),
    date_of_birth DATE,
    address VARCHAR(255),
    city VARCHAR(80),
    state VARCHAR(80),
    postal_code VARCHAR(20),
    emergency_contact_name VARCHAR(120),
    emergency_contact_phone VARCHAR(24),
    licence_number VARCHAR(64),
    licence_expiry DATE,
    verification_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    avatar_url VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE staff_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    employee_code VARCHAR(40) NOT NULL UNIQUE,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(160) NOT NULL,
    phone VARCHAR(24),
    assigned_location_id BIGINT,
    department VARCHAR(80),
    designation VARCHAR(80),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    document_type VARCHAR(40) NOT NULL,
    document_number VARCHAR(80),
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    content_type VARCHAR(100),
    file_size BIGINT NOT NULL DEFAULT 0,
    verification_status VARCHAR(24) NOT NULL DEFAULT 'PENDING',
    rejection_reason VARCHAR(500),
    verified_by BIGINT,
    verified_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_doc_user (user_id),
    INDEX idx_doc_status (verification_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

USE vehicle_db;
CREATE TABLE vehicle_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL UNIQUE,
    slug VARCHAR(60) NOT NULL UNIQUE,
    description VARCHAR(255),
    icon VARCHAR(60),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE locations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL,
    city VARCHAR(80) NOT NULL,
    state VARCHAR(80) NOT NULL,
    address VARCHAR(255) NOT NULL,
    postal_code VARCHAR(20),
    latitude DECIMAL(10, 7),
    longitude DECIMAL(10, 7),
    phone VARCHAR(24),
    opening_hours VARCHAR(120) DEFAULT '07:00 AM - 10:00 PM',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE vehicles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(140) NOT NULL,
    brand VARCHAR(80) NOT NULL,
    model VARCHAR(80) NOT NULL,
    registration_number VARCHAR(40) NOT NULL UNIQUE,
    category_id BIGINT NOT NULL,
    location_id BIGINT NOT NULL,
    fuel_type VARCHAR(24) NOT NULL,
    transmission VARCHAR(24) NOT NULL,
    seating_capacity INT NOT NULL,
    model_year INT NOT NULL,
    description TEXT,
    price_per_hour DECIMAL(10, 2) NOT NULL,
    price_per_day DECIMAL(10, 2) NOT NULL,
    security_deposit DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    mileage_limit_per_day INT NOT NULL DEFAULT 250,
    extra_km_charge DECIMAL(8, 2) NOT NULL DEFAULT 10.00,
    odometer_km INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
    featured BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_vehicle_category FOREIGN KEY (category_id) REFERENCES vehicle_categories(id),
    CONSTRAINT fk_vehicle_location FOREIGN KEY (location_id) REFERENCES locations(id),
    INDEX idx_vehicle_status_loc (status, location_id),
    INDEX idx_vehicle_category (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE vehicle_images (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    alt_text VARCHAR(200),
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    display_order INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_img_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO vehicle_categories (name, slug, description, icon) VALUES
    ('Hatchback', 'hatchback', 'Compact, fuel-efficient city cars perfect for daily commutes', 'car'),
    ('Sedan', 'sedan', 'Comfortable executive sedans for business and family travel', 'car-front'),
    ('SUV', 'suv', 'Spacious utility vehicles built for highways and weekend getaways', 'truck'),
    ('Luxury', 'luxury', 'Premium flagship vehicles with refined comfort and performance', 'crown'),
    ('Bike', 'bike', 'Cruiser and touring motorcycles for thrilling open-road rides', 'bike'),
    ('Scooter', 'scooter', 'Agile urban scooters for effortless short-distance trips', 'zap'),
    ('Van', 'van', 'Multi-seater vans ideal for group excursions and airport transfers', 'bus');

INSERT INTO locations (name, city, state, address, postal_code, latitude, longitude, phone) VALUES
    ('Indiranagar Hub', 'Bengaluru', 'Karnataka', '100 Feet Road, Indiranagar', '560038', 12.9784, 77.6408, '+91-80-4123-0001'),
    ('Kempegowda Airport Terminal', 'Bengaluru', 'Karnataka', 'KIAL Arrival Parking Zone B', '560300', 13.1986, 77.7066, '+91-80-4123-0002'),
    ('Bandra West Station', 'Mumbai', 'Maharashtra', 'Linking Road, Bandra West', '400050', 19.0596, 72.8295, '+91-22-4123-0003'),
    ('Connaught Place Hub', 'New Delhi', 'Delhi', 'Block B, Inner Circle, CP', '110001', 28.6315, 77.2167, '+91-11-4123-0004'),
    ('HITEC City Center', 'Hyderabad', 'Telangana', 'Cyber Towers Main Road, Madhapur', '500081', 17.4486, 78.3908, '+91-40-4123-0005'),
    ('Koregaon Park Hub', 'Pune', 'Maharashtra', 'Lane 6, Koregaon Park', '411001', 18.5362, 73.8940, '+91-20-4123-0006');

INSERT INTO vehicles (name, brand, model, registration_number, category_id, location_id, fuel_type, transmission, seating_capacity, model_year, description, price_per_hour, price_per_day, security_deposit, mileage_limit_per_day, extra_km_charge, odometer_km, status, featured) VALUES
    ('Maruti Swift ZXi+', 'Maruti Suzuki', 'Swift', 'KA-01-RW-1001', 1, 1, 'PETROL', 'AUTOMATIC', 5, 2024, 'Agile city hatchback with wireless CarPlay, cruise control, and impressive mileage.', 149.00, 1499.00, 3000.00, 250, 9.00, 12450, 'AVAILABLE', TRUE),
    ('Hyundai i20 Asta', 'Hyundai', 'i20', 'MH-02-RW-1002', 1, 3, 'PETROL', 'MANUAL', 5, 2024, 'Feature-packed premium hatchback with sunroof, Bose audio, and spacious cabin.', 169.00, 1699.00, 3000.00, 250, 9.50, 8900, 'AVAILABLE', FALSE),
    ('Honda City ZX CVT', 'Honda', 'City', 'KA-01-RW-2001', 2, 1, 'PETROL', 'AUTOMATIC', 5, 2024, 'Iconic executive sedan offering refined ride comfort, ADAS safety suite, and huge boot.', 229.00, 2299.00, 5000.00, 300, 12.00, 15200, 'AVAILABLE', TRUE),
    ('Skoda Slavia Style', 'Skoda', 'Slavia', 'DL-01-RW-2002', 2, 4, 'PETROL', 'AUTOMATIC', 5, 2023, 'Turbocharged European sedan with punchy acceleration and highway composure.', 249.00, 2499.00, 5000.00, 300, 13.00, 21300, 'AVAILABLE', FALSE),
    ('Hyundai Creta SX(O)', 'Hyundai', 'Creta', 'KA-01-RW-3001', 3, 2, 'DIESEL', 'AUTOMATIC', 5, 2024, 'Panoramic sunroof, ventilated seats, and effortless highway cruising for family trips.', 299.00, 2999.00, 6000.00, 300, 14.00, 18400, 'AVAILABLE', TRUE),
    ('Mahindra XUV700 AX7', 'Mahindra', 'XUV700', 'TS-09-RW-3002', 3, 5, 'DIESEL', 'AUTOMATIC', 7, 2024, 'Seven-seater flagship SUV with dual HD displays, Level-2 ADAS, and powerful turbo diesel.', 399.00, 3999.00, 8000.00, 300, 16.00, 11200, 'AVAILABLE', TRUE),
    ('BMW 3 Series Gran Limousine', 'BMW', '330Li', 'MH-02-RW-4001', 4, 3, 'PETROL', 'AUTOMATIC', 5, 2024, 'Executive luxury sedan with extended legroom, ambient cabin, and signature BMW dynamics.', 899.00, 8999.00, 20000.00, 250, 35.00, 6400, 'AVAILABLE', TRUE),
    ('Mercedes-Benz GLC 300', 'Mercedes-Benz', 'GLC', 'DL-01-RW-4002', 4, 4, 'PETROL', 'AUTOMATIC', 5, 2024, 'Sophisticated luxury SUV blending whisper-quiet comfort with commanding road presence.', 1199.00, 11999.00, 25000.00, 250, 42.00, 4100, 'AVAILABLE', TRUE),
    ('Royal Enfield Classic 350', 'Royal Enfield', 'Classic 350', 'KA-01-RW-5001', 5, 1, 'PETROL', 'MANUAL', 2, 2024, 'Timeless cruiser motorcycle tuned for smooth touring across city avenues and ghat roads.', 99.00, 899.00, 2000.00, 200, 6.00, 9800, 'AVAILABLE', TRUE),
    ('KTM Duke 390', 'KTM', '390 Duke', 'MH-12-RW-5002', 5, 6, 'PETROL', 'MANUAL', 2, 2024, 'Lightweight performance naked bike with quickshifter, ride modes, and sharp cornering.', 149.00, 1399.00, 3000.00, 200, 8.00, 5600, 'AVAILABLE', TRUE),
    ('Royal Enfield Himalayan 450', 'Royal Enfield', 'Himalayan', 'TS-09-RW-5003', 5, 5, 'PETROL', 'MANUAL', 2, 2024, 'Adventure tourer built for long highway stretches and rugged weekend trails.', 159.00, 1499.00, 3000.00, 250, 7.50, 7200, 'AVAILABLE', FALSE),
    ('Ather 450X Gen 3', 'Ather', '450X', 'KA-01-RW-6001', 6, 1, 'ELECTRIC', 'AUTOMATIC', 2, 2024, 'Smart electric scooter with touchscreen navigation, warp mode, and fast charging.', 69.00, 499.00, 1000.00, 100, 4.00, 4200, 'AVAILABLE', TRUE),
    ('Honda Activa 6G', 'Honda', 'Activa', 'MH-12-RW-6002', 6, 6, 'PETROL', 'AUTOMATIC', 2, 2024, 'Dependable everyday scooter ideal for nimble city errands and campus commutes.', 49.00, 399.00, 1000.00, 100, 3.50, 13100, 'AVAILABLE', FALSE),
    ('Toyota Innova Crysta VX', 'Toyota', 'Innova Crysta', 'KA-01-RW-7001', 7, 2, 'DIESEL', 'MANUAL', 7, 2023, 'Benchmark family MPV with captain seats, dual-zone AC, and bulletproof reliability.', 349.00, 3499.00, 7000.00, 300, 15.00, 26500, 'AVAILABLE', FALSE);

INSERT INTO vehicle_images (vehicle_id, image_url, alt_text, is_primary, display_order) VALUES
    (1, 'https://images.unsplash.com/photo-1549317661-bd32c8ce0db2?auto=format&fit=crop&w=1000&q=80', 'Maruti Swift ZXi+', TRUE, 0),
    (2, 'https://images.unsplash.com/photo-1503376780353-7e6692767b70?auto=format&fit=crop&w=1000&q=80', 'Hyundai i20 Asta', TRUE, 0),
    (3, 'https://images.unsplash.com/photo-1552519507-da3b142c6e3d?auto=format&fit=crop&w=1000&q=80', 'Honda City ZX CVT', TRUE, 0),
    (4, 'https://images.unsplash.com/photo-1494976388531-d1058494cdd8?auto=format&fit=crop&w=1000&q=80', 'Skoda Slavia Style', TRUE, 0),
    (5, 'https://images.unsplash.com/photo-1519641471654-76ce0107ad1b?auto=format&fit=crop&w=1000&q=80', 'Hyundai Creta SX(O)', TRUE, 0),
    (6, 'https://images.unsplash.com/photo-1533473359331-0135ef1b58bf?auto=format&fit=crop&w=1000&q=80', 'Mahindra XUV700 AX7', TRUE, 0),
    (7, 'https://images.unsplash.com/photo-1555215695-3004980ad54e?auto=format&fit=crop&w=1000&q=80', 'BMW 3 Series Gran Limousine', TRUE, 0),
    (8, 'https://images.unsplash.com/photo-1618843479313-40f8afb4b4d8?auto=format&fit=crop&w=1000&q=80', 'Mercedes-Benz GLC 300', TRUE, 0),
    (9, 'https://images.unsplash.com/photo-1558981806-ec527fa84c39?auto=format&fit=crop&w=1000&q=80', 'Royal Enfield Classic 350', TRUE, 0),
    (10, 'https://images.unsplash.com/photo-1568772585407-9361f9bf3a87?auto=format&fit=crop&w=1000&q=80', 'KTM Duke 390', TRUE, 0),
    (11, 'https://images.unsplash.com/photo-1558981403-c5f9899a28bc?auto=format&fit=crop&w=1000&q=80', 'Royal Enfield Himalayan 450', TRUE, 0),
    (12, 'https://images.unsplash.com/photo-1571068316344-75bc76f77890?auto=format&fit=crop&w=1000&q=80', 'Ather 450X Gen 3', TRUE, 0),
    (13, 'https://images.unsplash.com/photo-1609630875171-b1321377ee65?auto=format&fit=crop&w=1000&q=80', 'Honda Activa 6G', TRUE, 0),
    (14, 'https://images.unsplash.com/photo-1544636331-e26879cd4d9b?auto=format&fit=crop&w=1000&q=80', 'Toyota Innova Crysta VX', TRUE, 0);

