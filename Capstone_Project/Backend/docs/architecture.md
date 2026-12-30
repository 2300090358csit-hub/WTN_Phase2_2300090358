# RentWheels — Architecture Documentation

## 1. Architectural Style

RentWheels follows a **database-per-service Microservices Architecture** using **Spring Boot 3.3.5**, **Spring Cloud 2023.0.3**, **MySQL 8**, **Apache Kafka 3.8 (KRaft mode)**, and a **React 18 (Vite + TypeScript)** SPA frontend.

### Core Principles
1. **Strict Database Isolation**: Every microservice owns its own MySQL schema and Flyway migration history. Direct cross-database queries are forbidden.
2. **Single Public Entry Point**: All client traffic enters through `api-gateway` (`:8080`), which enforces CORS, rate limiting, and JWT authentication before routing to services discovered via Eureka.
3. **Defense in Depth**: Downstream services independently validate JWT tokens via Spring Security (`OncePerRequestFilter`) and enforce `@PreAuthorize` role checks plus resource ownership checks.
4. **Synchronous + Asynchronous Communication**:
   - **OpenFeign** for synchronous request-response lookups (`booking-service` → `vehicle-service`, `reporting-service` → `booking/payment/vehicle/user/maintenance`).
   - **Apache Kafka (`spring-kafka`)** for durable, partitioned event streaming and decoupled side effects (payment confirmation → booking confirmed, status updates → vehicle status, all events → notifications).

## 2. Service Inventory

| Service | Port | Schema | Primary Responsibility |
|---|---|---|---|
| `discovery-server` | 8761 | — | Eureka registry for dynamic service discovery |
| `api-gateway` | 8080 | — | Routing, JWT filter, header sanitization, CORS, token-bucket rate limit |
| `auth-service` | 8081 | `auth_db` | Auth, JWT + opaque refresh token rotation, password reset, admin audit logs |
| `user-service` | 8082 | `user_db` | Customer & staff profiles, document uploads, licence verification |
| `vehicle-service` | 8083 | `vehicle_db` | Vehicle catalog, categories, locations, image uploads, availability status |
| `booking-service` | 8084 | `booking_db` | Transactional booking engine, locking, half-open overlap check, pricing, coupons, seasonal rules |
| `payment-service` | 8085 | `payment_db` | Order creation, HMAC signature verification, idempotent capture, refunds, OpenPDF invoices |
| `notification-service` | 8086 | `notification_db` | Kafka consumer (`notification-service-group`), in-app notification inbox, SMTP/log email dispatcher |
| `review-service` | 8087 | `review_db` | Vehicle reviews, ratings summary, admin moderation |
| `maintenance-service` | 8088 | `maintenance_db` | Preventive maintenance records, pickup/return inspections, fuel/odometer/damage reports |
| `reporting-service` | 8089 | — | Aggregated KPIs, revenue & utilization analytics, CSV and PDF report exports |

## 3. Critical Workflows

### 3.1 Booking & Duplicate Prevention (`[pickup, return)`)
1. Customer calls `POST /api/bookings` with vehicle ID, pickup/return locations and timestamps, and optional coupon code.
2. `booking-service` fetches vehicle rate card from `vehicle-service` via OpenFeign and validates the vehicle is `ACTIVE`/`AVAILABLE` (not `INACTIVE` or `UNDER_MAINTENANCE`).
3. Inside `@Transactional`, `booking-service` ensures a lock row exists in `vehicle_booking_locks` for `vehicle_id` and executes `SELECT ... FOR UPDATE` to serialize concurrent requests for that vehicle.
4. Overlap query checks: `pickup_date_time < :return AND return_date_time > :pickup` for blocking statuses (`PENDING`, `AWAITING_PAYMENT`, `CONFIRMED`, `PICKUP_READY`, `ACTIVE`).
5. `PricingService` computes base rental, seasonal demand multiplier, coupon discount, GST, and security deposit on the server.
6. Booking is saved with status `AWAITING_PAYMENT`, `BookingStatusHistory` row is inserted, and `BOOKING_CREATED` event is published to Kafka topic `booking-events` (keyed by `bookingId`).

### 3.2 Payment Verification & Confirmation
1. Customer calls `POST /api/payments/orders` with `bookingId` and `Idempotency-Key`.
2. `payment-service` fetches the authoritative `totalAmount` from `booking-service` (never trusting frontend amounts).
3. Gateway order is created (Razorpay test mode or built-in HMAC mock gateway).
4. Customer submits payment callback to `POST /api/payments/verify` with `orderId`, `paymentId`, and `signature`.
5. `payment-service` validates the HMAC-SHA256 signature, records `SUCCEEDED`, prevents duplicate processing, and publishes `PAYMENT_SUCCEEDED` to Kafka topic `payment-events` (keyed by `bookingId`).
6. `booking-service` (`booking-service-group`) consumes `payment-events` and transitions booking `AWAITING_PAYMENT → CONFIRMED`, publishing `BOOKING_CONFIRMED` to `booking-events`.
7. `vehicle-service` (`vehicle-service-group`) marks vehicle `RESERVED`, and `notification-service` (`notification-service-group`) persists + emails confirmation.

### 3.3 Security & Token Lifecycle
- Access tokens (15 min default) are signed HS256 JWTs carrying `sub` (userId), `email`, `role`, `fullName`.
- Refresh tokens (7 days default) are cryptographically random opaque tokens stored SHA-256 hashed in `auth_db.refresh_tokens`. Every refresh rotates the token and revokes the previous one. Reuse of a revoked token invalidates all active tokens for that user.
- API Gateway strips client-sent `X-User-*` headers before re-injecting verified claims.

## 4. Apache Kafka Event Streaming Topology

Broker: **Apache Kafka 3.8 (KRaft mode — no Zookeeper required)** · Kafka UI: `:8090`
Serialization: `StringSerializer`/`JsonSerializer` (type headers disabled for loose coupling across microservices).

| Kafka Topic (3 Partitions) | Partition Key | Producer | Consumer Groups |
|---|---|---|---|
| `booking-events` | `bookingId` | `booking-service` | `vehicle-service-group`, `notification-service-group` |
| `payment-events` | `bookingId` | `payment-service` | `booking-service-group`, `notification-service-group` |
| `user-events` | `userId` | `user-service` | `notification-service-group` |
| `maintenance-events` | `vehicleId` | `maintenance-service` | `vehicle-service-group`, `notification-service-group` |

## 5. Phased Implementation Plan

1. **Phase 1**: Workspace structure, architecture docs, infra scripts, Eureka, API Gateway, MySQL schemas.
2. **Phase 2**: `auth-service` (JWT, refresh rotation, BCrypt, audit logs) & `user-service` (profiles, driving licence verification).
3. **Phase 3**: `vehicle-service` (fleet CRUD, categories, locations, images, search).
4. **Phase 4**: `booking-service` (pessimistic lock, overlap detection, pricing engine, coupons, seasonal pricing, status history).
5. **Phase 5**: `payment-service` (mock/Razorpay orders, HMAC verification, idempotency, refunds, OpenPDF invoices).
6. **Phase 6**: `notification-service`, `review-service`, `maintenance-service`, `reporting-service`.
7. **Phase 7**: React + TypeScript frontend (public site, auth, booking flow, Customer/Admin/Staff dashboards, charts, forms).
8. **Phase 8**: Unit/integration tests (JUnit 5/Mockito, Vitest/RTL, Playwright), Dockerfiles, Compose verification, docs polish.
