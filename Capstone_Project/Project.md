# RentWheels | Vehicle rental management
**WTN Phase 2 · 2300090358**

## Why build this system?

A customer may see a car advertised as available while another customer is paying for the same dates. A spreadsheet cannot reliably coordinate that race, price changes, deposits and returns. RentWheels gives customers a searchable fleet and a reservation record. Staff handle inspections and admins monitor bookings, payments and event delivery.

## System boundary

![Architecture](Architecture.png)

The React client uses the gateway on port 8080. Eureka lists the participating instances on 8761. Solid lines show requests and events. Dashed lines show the separate MySQL schemas. The reporting service aggregates API responses. No reporting database is required.

1. Auth checks a BCrypt password, issues an access JWT and stores refresh-token state. The gateway rejects requests without a valid token on protected routes. Services enforce roles and ownership. Use the local demo accounts only on an isolated machine.
2. Booking requests vehicle details through OpenFeign. It computes the price on the server. The booking transaction locks a per-vehicle row before checking overlaps. A rental ending at 10 am can be followed by another beginning at 10 am because the return endpoint is excluded.
3. The payment service creates an order using the booking identifier and an idempotency key. In MOCK mode the UI uses a test signature supplied by the server. No bank or payment network is involved.
4. Payment events can confirm the booking asynchronously. Notification consumes events and writes to its own schema. Check the event reference, not just the producer acknowledgement. Delivery may lag the HTTP response.
5. The gateway protects the vehicle route with Resilience4j. The window is six calls with at least three samples. A failure rate of 50% opens the circuit. The timeout is five seconds. After ten seconds two trial calls can close it. The fallback returns HTTP 503 with Retry-After and the circuit state. It never reports a failed reservation as successful.

## Data model

These are logical relationships. Cross-service identifiers are references across APIs and events, with no cross-schema foreign keys.

```mermaid
erDiagram
    USERS ||--o{ REFRESH_TOKENS : owns
    USERS ||--o{ BOOKINGS : makes
    VEHICLE_CATEGORIES ||--o{ VEHICLES : groups
    LOCATIONS ||--o{ VEHICLES : houses
    VEHICLES ||--o{ VEHICLE_IMAGES : displays
    VEHICLES ||--o{ BOOKINGS : reserved
    VEHICLES ||--o{ MAINTENANCE_RECORDS : needs
    BOOKINGS ||--o{ BOOKING_STATUS_HISTORY : tracks
    BOOKINGS ||--o{ PAYMENTS : attempts
    PAYMENTS ||--o{ REFUNDS : reverses
    BOOKINGS ||--o{ INVOICES : generates
    USERS ||--o{ NOTIFICATIONS : receives
```

See [Schema.sql](Schema.sql) for all 24 application tables, columns, indexes and seed rows. The source archive includes the original Flyway migrations and additional API and database notes in docs.

## Five-minute live evaluation

| Time | Show | Explain |
|---|---|---|
| 0–1 min | Home, fleet and vehicle details | Search by location and dates, inspect daily pricing and deposit. |
| 1–2 min | Architecture and schema | Follow one booking from the gateway to the vehicle service and explain the lock. |
| 2–3 min | Collection runner | Compare anonymous 401 with authenticated access. Show the quotation and mock checkout. Keep tokens hidden. |
| 3–4 min | Admin → Kafka Monitor | Show broker connectivity, payment and notification records. Match the test event reference. |
| 4–5 min | Outage drill and repository | Show a failed fleet response, recovery and the test results. Open the source archive and migrations. |

### Local outage drill

With the stack running, stop only the local vehicle container using `docker compose stop vehicle-service`. Request `GET http://localhost:8080/api/vehicles/featured` six times. Look for 503 and OPEN. Start it again using `docker compose start vehicle-service`. Wait for service registration, then retry twice after the ten-second interval. Eureka discovery caches may require another minute. Expect HTTP 200 and a list of vehicles.

## Limitations

Seed logins and payment hints are for local evaluation. Before deployment remove quick-fill accounts, rotate all keys, restrict service ports, require TLS, and replace the simulated checkout. External photos require network access. A production rollout also needs monitoring, recovery tests and event deduplication checks.
