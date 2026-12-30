# Day 13 · Student management microservices

Register a student, create a course and record a score through the gateway. Marks Service verifies references using OpenFeign and discovers services through Eureka. The student catalog uses a Resilience4j breaker around a direct HTTP call to Course Service. Set COURSE_URL to override its local address.

## Architecture

```mermaid
flowchart TD
 Client[Postman] --> GW[Gateway 8080]
 GW --> S[Student 8081]
 GW --> C[Course 8082]
 GW --> M[Marks 8083]
 GW -. discovery .-> E[Eureka 8761]
 S -. registers .-> E
 C -. registers .-> E
 M -. registers .-> E
 S -->|Resilience4j| C
 M -->|Feign| C
 M -->|Feign| S
 S --> K[Kafka student-events]
 K --> M
 S --> SD[(studentdb)]
 C --> CD[(coursedb)]
 M --> MD[(marksdb)]
```

## Database preparation

Use a fresh MySQL 8 lab instance on localhost:3306. Run [setup.sql](setup.sql) as a schema administrator. Set DB_USER and DB_PASSWORD in the environment of the three data services. The lab account needs CREATE, SELECT, INSERT and UPDATE on studentdb, coursedb and marksdb. Keep passwords outside the repository. Existing records persist between launches.

## Run

Use JDK 17 or 21 and Maven 3.9. Run `mvn clean package` from this folder. Each module uses its own pom.xml with Java sources beside it. Start each command in a separate terminal from this day’s folder. Run only one day at a time.

Start `java -jar broker/target/broker-1.0.0.jar` first. It runs a single-node Apache Kafka KRaft lab broker and creates student-events with one partition. Copy the printed KAFKA_BOOTSTRAP address into the environment of Student and Marks before starting them. For example, in PowerShell use `$env:KAFKA_BOOTSTRAP="localhost:PORT"` with the actual port. A new broker chooses a new port and has no previous events.

```sh
java -jar discovery/target/discovery-1.0.0.jar
java -jar course/target/course-1.0.0.jar
java -jar marks/target/marks-1.0.0.jar
java -jar student/target/student-1.0.0.jar
java -jar gateway/target/gateway-1.0.0.jar
```

Wait for the [Eureka dashboard](http://localhost:8761/) to show all four clients UP and allow the registry to refresh. Swagger UI is available on [Student](http://localhost:8081/swagger-ui/index.html), [Course](http://localhost:8082/swagger-ui/index.html) and [Marks](http://localhost:8083/swagger-ui/index.html). Stop the gateway and services before Eureka and Kafka.

Import [the Postman collection](Lab.postman_collection.json) and run it once with unused ID 1, or run `npx newman run Lab.postman_collection.json`. Reusing an existing ID causes a conflict.

Delivery is asynchronous. Refresh the registrations endpoint if the first GET returns an empty array. The collected output verifies the student name and ID after consumption. The training broker is temporary and intended for local practice.

## Backend evaluation and AI-assisted review

| Case | Expected result |
|---|---|
| POST /api/students with a new positive ID | 201 and a Kafka event |
| Repeat that ID | 409 and no duplicate row |
| GET /api/students/999 on a fresh database | 404 |
| POST /api/marks with score 101 | 400 |
| Retrieve a saved score via the gateway | 200 and the original student and course IDs |

**Exception diagnosis.** A duplicate primary key triggers Spring’s DuplicateKeyException. StudentService translates it to HTTP 409. Check the submitted ID, query the student table for that ID and distinguish a retried registration from a new student. To reproduce, send the first request twice. Correct a new registration by choosing an unused ID.

**SQL verification.** Execute [verify.sql](verify.sql) with read access to all three schemas after the collection. Its joins check the student, course and score, the average per course, and the Kafka consumer’s copy. See [actual results](results.txt).

**Service review.** StudentService validates before writing and waits for broker acknowledgement. A failed publish raises a runtime exception so the database transaction rolls back. A database commit can still fail after Kafka accepts the event. For production, store an outbox record with the student transaction and publish it asynchronously. Keep consumer writes idempotent. Use separate database users per service and replace the hard-coded timeout with configuration.

**Tests.** Run `mvn test` to check insert-before-publish order, validation and broker failure with JUnit and Mockito. [Eureka dashboard](screenshots/eureka.png) · [Swagger UI](screenshots/swagger.png)

[Newman report](newman.txt) · [Execution log](results.txt)

![Captured output](screenshots/results.png)
