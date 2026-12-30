# RentWheels — Setup, Running & Testing Guide

## 1. Prerequisites

- **Option A (Recommended — Docker)**: Docker Desktop with Docker Compose v2+.
- **Option B (Local Development)**:
  - Java 21 (Eclipse Temurin / OpenJDK 21)
  - Apache Maven 3.9+
  - Node.js 20+ & npm 10+
  - MySQL 8.0+
  - Apache Kafka 3.8+ (KRaft mode — optional if only testing REST CRUD)

## 2. Running with Docker Compose

```bash
# 1. Copy environment template
cp .env.example .env

# 2. (Optional) Edit .env to customize passwords, Razorpay keys, or SMTP credentials

# 3. Build and start the entire stack
docker compose up --build -d

# 4. Watch logs
docker compose logs -f api-gateway auth-service booking-service

# 5. Stop stack (keep volumes)
docker compose down

# 6. Stop stack and wipe databases
docker compose down -v
```

Once healthy:
- Frontend: `http://localhost:3000`
- API Gateway: `http://localhost:8080`
- Eureka Dashboard: `http://localhost:8761`
- Kafka UI (topics, messages, consumer groups): `http://localhost:8090`

## 3. Running Services Locally (Without Docker)

1. Initialize databases in MySQL 8:
   ```sql
   SOURCE infrastructure/mysql/init.sql;
   ```
2. Export shared environment variables (PowerShell example):
   ```powershell
   $env:DB_USERNAME="rentwheels"
   $env:DB_PASSWORD="change_me_db_password_123"
   $env:JWT_SECRET="change_me_to_a_long_random_256bit_secret_key_for_rentwheels_2026"
   $env:EUREKA_URL="http://localhost:8761/eureka/"
   $env:KAFKA_BOOTSTRAP_SERVERS="localhost:9092"
   ```
3. Start services in order:
   ```powershell
   cd backend/discovery-server; mvn spring-boot:run
   cd backend/api-gateway;      mvn spring-boot:run
   # Then start business services in separate terminals:
   # auth-service, user-service, vehicle-service, booking-service,
   # payment-service, notification-service, review-service,
   # maintenance-service, reporting-service
   ```
4. Start frontend:
   ```powershell
   cd frontend/rentwheels-client
   npm install
   npm run dev
   ```
   Open `http://localhost:5173`.

## 4. Testing

### Backend (JUnit 5 + Mockito)
Run inside each microservice directory:
```bash
mvn test
```

### Frontend (Vitest + React Testing Library)
```bash
cd frontend/rentwheels-client
npm test
```

### End-to-End (Playwright)
```bash
cd frontend/rentwheels-client
npx playwright install
npm run test:e2e
```

## 5. Sample Accounts (`SEED_ENABLED=true`)

| Role | Email | Password |
|---|---|---|
| Admin | `admin@rentwheels.com` | `Admin@12345` |
| Staff | `staff@rentwheels.com` | `Staff@12345` |
| Customer | `customer@rentwheels.com` | `Customer@12345` |

> Note: Always change default passwords and `JWT_SECRET` in `.env` before deploying to any public environment.

## 6. Sample Coupons

| Code | Discount | Details |
|---|---|---|
| `WELCOME10` | 10% off | Min order ₹500, max discount ₹1,000 |
| `WEEKEND15` | 15% off | Min order ₹1,500, max discount ₹2,000 |
| `FLAT500` | ₹500 off | Min order ₹2,500 |
