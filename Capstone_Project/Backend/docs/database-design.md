# RentWheels — Database Design

All schemas use **MySQL 8.0**, `utf8mb4_unicode_ci`, `InnoDB`, and **Flyway** migrations (`src/main/resources/db/migration/V1__init.sql`).

---

## 1. `auth_db` (`auth-service`)
- **`roles`**: `id`, `name` (UNIQUE: `CUSTOMER`, `ADMIN`, `STAFF`), `description`.
- **`users`**: `id`, `full_name`, `email` (UNIQUE), `phone`, `password_hash`, `role_id` (FK → `roles.id`), `active`, `email_verified`, `created_at`, `updated_at`.
- **`refresh_tokens`**: `id`, `user_id` (FK → `users.id`), `token_hash` (UNIQUE), `expires_at`, `revoked`, `replaced_by_hash`, `created_at`.
- **`password_reset_tokens`**: `id`, `user_id` (FK → `users.id`), `token_hash` (UNIQUE), `expires_at`, `used`, `created_at`.
- **`audit_logs`**: `id`, `actor_user_id`, `actor_email`, `actor_role`, `action`, `resource_type`, `resource_id`, `details`, `ip_address`, `created_at`.

## 2. `user_db` (`user-service`)
- **`customer_profiles`**: `id`, `user_id` (UNIQUE), `full_name`, `email`, `phone`, `date_of_birth`, `address`, `city`, `state`, `postal_code`, `emergency_contact_name`, `emergency_contact_phone`, `licence_number`, `licence_expiry`, `verification_status` (`PENDING`/`VERIFIED`/`REJECTED`), `avatar_url`, `created_at`, `updated_at`.
- **`staff_profiles`**: `id`, `user_id` (UNIQUE), `employee_code` (UNIQUE), `full_name`, `email`, `phone`, `assigned_location_id`, `department`, `designation`, `active`, `created_at`, `updated_at`.
- **`documents`**: `id`, `user_id`, `document_type` (`DRIVING_LICENCE_FRONT`, `DRIVING_LICENCE_BACK`, `GOVERNMENT_ID`, `ADDRESS_PROOF`), `document_number`, `file_name`, `file_path`, `content_type`, `file_size`, `verification_status` (`PENDING`/`VERIFIED`/`REJECTED`), `rejection_reason`, `verified_by`, `verified_at`, `created_at`, `updated_at`.

## 3. `vehicle_db` (`vehicle-service`)
- **`vehicle_categories`**: `id`, `name` (UNIQUE), `slug` (UNIQUE), `description`, `icon`, `active`, `created_at`, `updated_at`.
  - Seeded: `Hatchback`, `Sedan`, `SUV`, `Luxury`, `Bike`, `Scooter`, `Van`.
- **`locations`**: `id`, `name`, `city`, `state`, `address`, `postal_code`, `latitude`, `longitude`, `phone`, `opening_hours`, `active`, `created_at`, `updated_at`.
- **`vehicles`**: `id`, `name`, `brand`, `model`, `registration_number` (UNIQUE), `category_id` (FK), `location_id` (FK), `fuel_type` (`PETROL`/`DIESEL`/`ELECTRIC`/`HYBRID`/`CNG`), `transmission` (`MANUAL`/`AUTOMATIC`), `seating_capacity`, `model_year`, `description`, `price_per_hour`, `price_per_day`, `security_deposit`, `mileage_limit_per_day`, `extra_km_charge`, `odometer_km`, `status` (`AVAILABLE`/`RESERVED`/`RENTED`/`UNDER_MAINTENANCE`/`INACTIVE`), `featured`, `created_at`, `updated_at`.
- **`vehicle_images`**: `id`, `vehicle_id` (FK), `image_url`, `alt_text`, `is_primary`, `display_order`, `created_at`.

## 4. `booking_db` (`booking-service`)
- **`vehicle_booking_locks`**: `vehicle_id` (PK), `updated_at` — used with `SELECT ... FOR UPDATE` to guarantee zero race conditions during concurrent booking creation.
- **`coupons`**: `id`, `code` (UNIQUE), `description`, `discount_type` (`PERCENTAGE`/`FIXED`), `discount_value`, `min_order_amount`, `max_discount_amount`, `valid_from`, `valid_to`, `usage_limit`, `used_count`, `active`, `created_at`, `updated_at`.
- **`pricing_rules`**: `id`, `name`, `category_id` (nullable), `start_date`, `end_date`, `multiplier`, `weekend_only`, `active`, `created_at`, `updated_at`.
- **`bookings`**: `id`, `booking_code` (UNIQUE), `customer_id`, `customer_name`, `customer_email`, `vehicle_id`, `vehicle_name`, `vehicle_registration`, `pickup_location_id`, `return_location_id`, `pickup_date_time`, `return_date_time`, `actual_pickup_time`, `actual_return_time`, `assigned_staff_id`, `status` (`PENDING`, `AWAITING_PAYMENT`, `CONFIRMED`, `PICKUP_READY`, `ACTIVE`, `COMPLETED`, `CANCELLED`, `REJECTED`, `EXPIRED`), `base_amount`, `seasonal_adjustment`, `coupon_code`, `discount_amount`, `tax_amount`, `security_deposit`, `late_fee`, `extra_km_charge`, `fuel_charge`, `damage_charge`, `cancellation_fee`, `total_amount`, `final_settlement_amount`, `notes`, `cancellation_reason`, `expires_at`, `created_at`, `updated_at`.
  - Composite index: `idx_booking_vehicle_window (vehicle_id, status, pickup_date_time, return_date_time)`.
- **`booking_status_history`**: `id`, `booking_id` (FK), `previous_status`, `new_status`, `changed_by_id`, `changed_by_role`, `reason`, `created_at`.

## 5. `payment_db` (`payment-service`)
- **`payments`**: `id`, `payment_reference` (UNIQUE), `booking_id`, `booking_code`, `customer_id`, `idempotency_key` (UNIQUE), `provider` (`MOCK`/`RAZORPAY`), `provider_order_id` (UNIQUE), `provider_payment_id`, `provider_signature`, `amount`, `currency`, `payment_method`, `status` (`CREATED`/`PENDING`/`SUCCEEDED`/`FAILED`/`REFUNDED`/`PARTIALLY_REFUNDED`), `failure_reason`, `paid_at`, `created_at`, `updated_at`.
- **`refunds`**: `id`, `refund_reference` (UNIQUE), `payment_id` (FK), `booking_id`, `customer_id`, `amount`, `reason`, `status` (`PENDING`/`PROCESSED`/`FAILED`), `processed_by`, `processed_at`, `created_at`.
- **`invoices`**: `id`, `invoice_number` (UNIQUE), `booking_id`, `booking_code`, `payment_id` (FK), `customer_id`, `subtotal`, `discount_amount`, `tax_amount`, `deposit_amount`, `extra_charges`, `total_amount`, `issued_at`.

## 6. `notification_db` (`notification-service`)
- **`notifications`**: `id`, `user_id`, `recipient_email`, `channel` (`IN_APP`/`EMAIL`), `event_type`, `title`, `message`, `reference_type`, `reference_id`, `is_read`, `email_sent`, `email_error`, `created_at`.

## 7. `review_db` (`review-service`)
- **`reviews`**: `id`, `booking_id` (UNIQUE), `vehicle_id`, `customer_id`, `customer_name`, `rating` (1–5), `title`, `comment`, `status` (`PUBLISHED`/`FLAGGED`/`HIDDEN`), `admin_reply`, `created_at`, `updated_at`.

## 8. `maintenance_db` (`maintenance-service`)
- **`maintenance_records`**: `id`, `vehicle_id`, `vehicle_name`, `maintenance_type` (`ROUTINE_SERVICE`/`REPAIR`/`TIRE_CHANGE`/`INSPECTION`/`CLEANING`/`DAMAGE_REPAIR`), `title`, `description`, `cost`, `service_date`, `next_service_date`, `vendor_name`, `status` (`SCHEDULED`/`IN_PROGRESS`/`COMPLETED`/`CANCELLED`), `reported_by`, `created_at`, `updated_at`.
- **`inspections`**: `id`, `booking_id`, `vehicle_id`, `inspection_type` (`PICKUP`/`RETURN`), `inspector_id`, `inspector_name`, `odometer_reading`, `fuel_level_percent`, `exterior_condition`, `interior_condition`, `has_damage`, `damage_description`, `estimated_damage_cost`, `extra_km_count`, `notes`, `inspected_at`, `created_at`.
