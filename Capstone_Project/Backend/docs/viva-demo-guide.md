# RentWheels — Project Demonstration & Viva Guide

Aligned with the **100-mark evaluation rubric**:

| Component | Marks | Where It Lives in RentWheels |
|---|---|---|
| Problem understanding & requirements | 10 | Full SRS coverage across `README.md`, `docs/architecture.md`, `docs/database-design.md` |
| Frontend development (React) | 15 | `frontend/rentwheels-client/` (React 18 + Vite + TS + Tailwind + React Query + Zustand + RHF/Zod + Recharts) |
| Spring Boot microservices architecture | 20 | 11 independent Spring Boot 3.3.5 services + Eureka (`:8761`) + Spring Cloud Gateway (`:8080`) + OpenFeign |
| AuthService and JWT security | 10 | `auth-service` (BCrypt, HS256 JWT, SHA-256 opaque refresh-token rotation w/ reuse detection, RBAC, audit logs) |
| Database integration and REST APIs | 15 | MySQL 8 + 8 isolated DBs + Flyway `V1__init.sql` + DTOs + pagination/sorting + Swagger/OpenAPI |
| Kafka implementation | 10 | Apache Kafka 3.8 (KRaft mode) + Kafka UI (`:8090`) + 4 partitioned topics + 3 consumer groups |
| Testing and exception handling | 10 | Global `@RestControllerAdvice` in every service + JUnit 5/Mockito (incl. Kafka listener tests) + Vitest + Playwright |
| Project demonstration and viva | 10 | This guide + live end-to-end walkthrough |

---

## 1. Recommended 5-Minute Live Demo Flow

1. **Infrastructure Overview (30s)**
   - Show **Eureka Dashboard** (`http://localhost:8761`) with all registered services.
   - Show the built-in **RentWheels Kafka Event Dashboard** (`http://localhost:5173/admin/kafka` — live broker health, topology, topics, consumer groups, real event stream, and **Publish Live Demo Event** button!) — and optionally **Kafka UI** (`http://localhost:8090` when using Docker).
2. **Public Website & Search (45s)**
   - Open `http://localhost:3000`, filter fleet by city/category/dates on `/vehicles`.
   - Open a vehicle details page, apply coupon `WELCOME10`, and point out live server-side pricing breakdown (base + seasonal multiplier + discount + 18% GST + refundable deposit).
3. **Auth & JWT Security (45s)**
   - Sign in using demo customer credentials (`customer@rentwheels.com` / `Customer@12345`).
   - Mention short-lived HS256 access tokens, SHA-256 hashed refresh-token rotation, API Gateway header stripping (`X-User-*`), and `@PreAuthorize` defense in depth.
4. **Booking + Payment + Kafka Flow (90s)**
   - Book the vehicle → show `AWAITING_PAYMENT` status.
   - Complete payment in checkout modal → `payment-service` verifies HMAC-SHA256 signature and publishes `PAYMENT_SUCCEEDED` to `payment-events`.
   - Refresh **Kafka UI** to show the live event JSON in `payment-events` and `booking-events`.
   - Open **Customer → My Bookings** (now `CONFIRMED`) and download the generated **PDF invoice**.
   - Open **Customer → Notifications** to show the in-app notification created by `notification-service`'s Kafka consumer.
5. **Admin & Staff Dashboards (60s)**
   - Sign in as `admin@rentwheels.com` → show Recharts analytics, export Bookings CSV & Executive PDF from `reporting-service`.
   - Sign in as `staff@rentwheels.com` → show Today's Pickups/Returns and record a damaged inspection (auto-creates maintenance ticket and publishes `MAINTENANCE_CREATED` to Kafka → `vehicle-service` flips vehicle to `UNDER_MAINTENANCE`).

---

## 2. Top Viva Questions & Strong Answers

**Q1. Why did you choose Apache Kafka over synchronous REST calls for notifications and status sync?**
> Kafka decouples producers from consumers so slow downstream work (like email sending or updating vehicle status) never blocks payment or booking checkout. Each topic has **3 partitions** keyed by entity ID (`bookingId`, `vehicleId`, `userId`) to guarantee strict ordering per entity, and independent **consumer groups** (`booking-service-group`, `vehicle-service-group`, `notification-service-group`) allow multiple services to react to the same event without coupling.

**Q2. How do you prevent double booking when two users click "Book" simultaneously?**
> Inside `@Transactional`, `booking-service` executes an atomic `INSERT IGNORE` into `vehicle_booking_locks(vehicle_id)` followed by `SELECT ... FOR UPDATE` (`LockModeType.PESSIMISTIC_WRITE`). That serializes concurrent requests for the same vehicle in MySQL InnoDB even when zero bookings exist yet, before running the half-open `[pickup, return)` overlap query.

**Q3. How does your JWT refresh-token rotation prevent stolen-token abuse?**
> Refresh tokens are cryptographically random opaque tokens stored only as SHA-256 hashes in `auth_db.refresh_tokens`. Every call to `/api/auth/refresh` revokes the used token, stores `replaced_by_hash`, and issues a fresh pair. If a revoked token is ever replayed, `auth-service` immediately revokes **all** active tokens for that user.

**Q4. Why do you validate JWT in BOTH `api-gateway` and downstream microservices?**
> Defense in depth. The gateway rejects unauthenticated requests at the perimeter and strips spoofed `X-User-*` headers; each downstream service still verifies the Bearer JWT independently so even internal or direct calls cannot bypass RBAC or ownership checks.

**Q5. How do you guarantee customers cannot tamper with booking prices or payment amounts?**
> Zero-trust pricing: `booking-service` always fetches authoritative rates from `vehicle-service` via OpenFeign and calculates base rental, seasonal multiplier, coupon discount, GST, and deposit server-side. `payment-service` always fetches the booking total from `booking-service` and verifies payment signatures using constant-time HMAC-SHA256 comparison (`MessageDigest.isEqual`).

**Q6. What is KRaft mode in Kafka?**
> KRaft replaces Apache ZooKeeper with Kafka's built-in Raft consensus controller (`KAFKA_PROCESS_ROLES: broker,controller`), simplifying deployment to a single lightweight container with faster startup and metadata recovery.
