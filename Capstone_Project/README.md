# RentWheels · Vehicle Rental Management
**Wipro TalentNext Phase 2 | 2300090358**

[Frontend](Frontend/rentwheels-client/) · [Backend](Backend/services/) · [Submission files](Backend/Submission/)

To run from a clone, open Capstone_Project/Backend and follow steps 2–5 below. Keep Frontend alongside Backend.
[Complete source ZIP](Backend/Submission/RentWheels-source.zip) · [Demo video](Backend/Submission/Demo.mp4) · [Project report and live demo guide](Backend/Submission/Project.md) · [Test results](Backend/Submission/Newman.txt)

RentWheels lets customers compare vehicles, reserve dates and retrieve invoices. Staff and admins manage rentals and monitor events. The [original repository](https://github.com/2300090358csit-hub/Vehicle_rental/tree/35d5cef8f258a1e2cca0c8d6afb275c1adf74850) supplies the application. Use the **source ZIP here** for the evaluated version, including the new fleet circuit breaker.

![Service architecture](Backend/Submission/Architecture.png)

## Run locally

1. Download and extract [RentWheels-source.zip](Backend/Submission/RentWheels-source.zip). Open the RentWheels directory containing docker-compose.yml. Install Docker with Compose v2 and allow enough memory for 11 Java processes, MySQL and Kafka.
2. Copy .env.example to .env. Set unique local values for JWT_SECRET (at least 32 random bytes), MYSQL_ROOT_PASSWORD and MYSQL_PASSWORD. Keep MYSQL_USER set to rentwheels and PAYMENT_PROVIDER set to MOCK. Keep this demo on an isolated machine.
3. Run `docker compose up --build -d`. Check `docker compose ps` and [Eureka](http://localhost:8761). Wait for registration before trying the [frontend](http://localhost:3000) and [fleet endpoint](http://localhost:8080/api/vehicles/featured).
4. Import [RentWheels.postman_collection.json](Backend/Submission/RentWheels.postman_collection.json) in Postman. On a fresh local demo database run in order with **1200 ms delay**. This creates a reservation for vehicle 1, a simulated payment and a test event. Repeat runs on overlapping dates can hit the booking lock. Adjust both date scripts or use a fresh test instance. Clear saved token variables before sharing a collection.
5. Choose Customer or Admin on the login screen, sign in and compare the booking records. Open Kafka Monitor as Admin. Follow [the live evaluation script](Backend/Submission/Project.md) for the outage drill. Stop locally with `docker compose down`.

## Database and API

[init.sql](Backend/Submission/init.sql) creates eight databases and grants privileges to the existing rentwheels account. Compose handles initial setup. Flyway applies the individual migrations on service startup. [Schema.sql](Backend/Submission/Schema.sql) combines all eight migrations for review or manual use on empty schemas. Avoid running it on a Flyway-managed instance.

The archive contains backend, frontend, infrastructure, startup scripts, tests and docs. See docs/api-documentation.md for REST routes and docs/database-design.md for schema notes.

## Verification

All 11 modules packaged and started locally with Java 21, MySQL 8.4 and a local Apache Kafka KRaft broker. The local Maven build targeted Java 17 bytecode. The React production build and VehicleCard test passed. The [Newman run](Backend/Submission/Newman.txt) passed **47 assertions across 19 requests**. During startup, the gateway returned 503 and OPEN while the fleet was unavailable. Five consecutive fleet requests returned 200 after service discovery recovered. The Docker Compose deployment and full backend unit suite were not run. The [63-second video](Backend/Submission/Demo.mp4) is a silent, captioned walkthrough of the tested screens.

## Screenshots

[Home](Backend/Submission/01-Home.png) · [Fleet](Backend/Submission/02-Fleet.png) · [Vehicle details](Backend/Submission/03-Details.png) · [Sign in](Backend/Submission/04-Login.png) · [Customer booking](Backend/Submission/05-Booking.png) · [Admin bookings](Backend/Submission/06-Admin.png) · [Kafka monitor](Backend/Submission/07-Kafka.png)

![Kafka monitor after the evaluation run](Backend/Submission/07-Kafka.png)

[Submission repository](https://github.com/2300090358csit-hub/WTN_Phase2_2300090358/tree/main/Capstone_Project)
