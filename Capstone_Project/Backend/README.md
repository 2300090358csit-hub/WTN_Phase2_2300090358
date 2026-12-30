# RentWheels — Vehicle Rental Management System

**RentWheels** is a full-stack, production-style **Vehicle Rental Management System** built with **React (Vite + TypeScript + Tailwind CSS)** and **Spring Boot 3.3 Microservices (Java 21)**, featuring Eureka service discovery, Spring Cloud API Gateway, JWT authentication with refresh-token rotation, pessimistic-lock duplicate booking prevention, server-side pricing & coupon engine, HMAC-verified payment processing & PDF invoices, **Apache Kafka** event-driven streaming, and role-based dashboards for **Customers**, **Admins**, and **Staff**.

## Architecture Snapshot

```text
React Frontend (Vite/TS) ──▶ API Gateway (:8080) ──▶ Eureka Discovery (:8761)
                                   │
       ┌───────────────┬───────────┼───────────┬───────────────┐
       ▼               ▼           ▼           ▼               ▼
  auth-service    user-service  vehicle-svc booking-svc   payment-svc
    (:8081)         (:8082)      (:8083)     (:8084)        (:8085)
    auth_db         user_db     vehicle_db  booking_db     payment_db
       │               │           │           │               │
       └───────────────┴───────────┴─────┬─────┴───────────────┘
                                         ▼
                       Apache Kafka (KRaft · 4 Topics)
          booking-events · payment-events · user-events · maintenance-events
                                         │
       ┌───────────────┬─────────────────┴───────────────┐
       ▼               ▼                 ▼               ▼
notification-svc  review-svc      maintenance-svc   reporting-svc
    (:8086)         (:8087)          (:8088)          (:8089)
notification_db    review_db      maintenance_db    (OpenFeign aggregator)
```

## Key Features

- **3 Role-Based Dashboards**: Separate experiences for **Customer**, **Admin**, and **Staff**.
- **Complete Booking Workflow**: Location + date/time search → vehicle selection → live backend pricing → coupon application → booking lock → payment → confirmation → notification → pickup inspection → return inspection → invoice PDF.
- **Duplicate Booking Prevention**: Half-open rental intervals `[pickup, return)` protected by per-vehicle pessimistic row locks (`SELECT ... FOR UPDATE` on `vehicle_booking_locks`) inside `@Transactional`.
- **Zero-Trust Pricing & Payments**: Backend recalculates rental, seasonal demand multiplier, coupon discount, GST tax, security deposit, late fee, extra km fee, fuel & damage charges. Payment signatures are verified server-side with HMAC-SHA256 and idempotency keys.
- **PDF Invoices & Exportable Reports**: OpenPDF generates customer invoices and admin reports; CSV export supported out of the box.
- **Async Event Bus**: **Apache Kafka (KRaft mode)** with 4 partitioned topics (`booking-events`, `payment-events`, `user-events`, `maintenance-events`) and 3 consumer groups driving automatic booking confirmation, vehicle status synchronization, email delivery, and in-app notifications.
- **Security**: BCrypt hashing, JWT access tokens, opaque refresh-token rotation with reuse detection, API Gateway rate limiting, CORS, method-level RBAC, ownership enforcement, and audit trail logging.

## Folder Structure

```text
├── ../Frontend/rentwheels-client/   # React 18 + Vite + TS + Tailwind + React Query
├── services/
│   ├── discovery-server/         # :8761 Netflix Eureka
│   ├── api-gateway/              # :8080 Spring Cloud Gateway + Auth + Rate Limiter
│   ├── auth-service/             # :8081 JWT, Refresh Rotation, Audit Trail
│   ├── user-service/             # :8082 Profiles, Driving Licences, Verification
│   ├── vehicle-service/          # :8083 Fleet, Categories, Locations, Images
│   ├── booking-service/          # :8084 Availability, Locking, Pricing, Coupons
│   ├── payment-service/          # :8085 Mock/Razorpay Gateway, Refunds, PDF Invoices
│   ├── notification-service/     # :8086 Kafka Consumer, Email & In-App Alerts
│   ├── review-service/           # :8087 Vehicle Ratings & Moderation
│   ├── maintenance-service/      # :8088 Maintenance, Inspections, Damage Reports
│   └── reporting-service/        # :8089 Analytics, Revenue/Utilization, CSV/PDF Export
├── infrastructure/mysql/init.sql # Creates 8 isolated MySQL 8 databases
├── docs/                         # Architecture, DB design, API docs, setup guide
├── docker-compose.yml            # Full stack orchestration
└── .env.example                  # Environment variables template
```

## Quick Start (Docker Compose)

```bash
cp .env.example .env
docker compose up --build -d
```

- **Web App**: http://localhost:3000
- **API Gateway**: http://localhost:8080
- **Eureka Dashboard**: http://localhost:8761
- **Kafka UI**: http://localhost:8090
- **Swagger UI (per service)**: `http://localhost:<port>/swagger-ui.html` (e.g., `8081`, `8083`, `8084`, `8085`)

## Sample Test Accounts (when `SEED_ENABLED=true`)

| Role | Email | Default Password (override via `.env`) |
|---|---|---|
| Admin | `admin@rentwheels.com` | `Admin@12345` |
| Staff | `staff@rentwheels.com` | `Staff@12345` |
| Customer | `customer@rentwheels.com` | `Customer@12345` |

## Documentation

- [Architecture Overview](docs/architecture.md)
- [Database Design](docs/database-design.md)
- [API Documentation](docs/api-documentation.md)
- [Setup, Testing & Deployment Guide](docs/setup-guide.md)
- [Viva & Live Demo Guide](docs/viva-demo-guide.md)
