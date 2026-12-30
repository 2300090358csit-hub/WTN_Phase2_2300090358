-- ============================================================
-- RentWheels Microservices - Separate MySQL 8 Databases
-- Each microservice owns exactly one database.
-- No cross-database queries or foreign keys are allowed.
-- ============================================================

CREATE DATABASE IF NOT EXISTS auth_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS user_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS vehicle_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS booking_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS payment_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS notification_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS review_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE DATABASE IF NOT EXISTS maintenance_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Grant the application user access to all service schemas.
-- (Password matches MYSQL_USER / MYSQL_PASSWORD in .env)
GRANT ALL PRIVILEGES ON auth_db.* TO 'rentwheels'@'%';
GRANT ALL PRIVILEGES ON user_db.* TO 'rentwheels'@'%';
GRANT ALL PRIVILEGES ON vehicle_db.* TO 'rentwheels'@'%';
GRANT ALL PRIVILEGES ON booking_db.* TO 'rentwheels'@'%';
GRANT ALL PRIVILEGES ON payment_db.* TO 'rentwheels'@'%';
GRANT ALL PRIVILEGES ON notification_db.* TO 'rentwheels'@'%';
GRANT ALL PRIVILEGES ON review_db.* TO 'rentwheels'@'%';
GRANT ALL PRIVILEGES ON maintenance_db.* TO 'rentwheels'@'%';
FLUSH PRIVILEGES;
