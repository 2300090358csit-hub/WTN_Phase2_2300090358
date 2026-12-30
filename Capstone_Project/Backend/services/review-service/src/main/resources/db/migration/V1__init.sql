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
