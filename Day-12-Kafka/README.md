# Day 12 · Student registration with Apache Kafka

Student Service stores a student and publishes a keyed message to student-events. The key is the student ID and the value is the name. Marks Service consumes the message, logs it and upserts the registration into its own H2 database. Replaying a message for the same ID updates one row.

```mermaid
flowchart TD
 A[POST /students] --> B[Student Service]
 B --> C[(Student H2)]
 B --> D[Kafka student-events]
 D --> E[Marks Service]
 E --> F[(Registrations in Marks H2)]
 F --> G[GET /marks/registrations]
```

## Run

Use JDK 17 or 21 and Maven 3.9. Run `mvn clean package` from this folder. Each module uses its own pom.xml with Java sources beside it. Start each command in a separate terminal from this day’s folder. Run only one day at a time.

Start `java -jar broker/target/broker-1.0.0.jar` first. It runs a single-node Apache Kafka KRaft lab broker and creates student-events with one partition. Copy the printed KAFKA_BOOTSTRAP address into the environment of Student and Marks before starting them. For example, in PowerShell use `$env:KAFKA_BOOTSTRAP="localhost:PORT"` with the actual port. A new broker chooses a new port and has no previous events.

```sh
java -jar marks/target/marks-1.0.0.jar
java -jar student/target/student-1.0.0.jar
```

Import [the Postman collection](Lab.postman_collection.json) and run it once with unused ID 1, or run `npx newman run Lab.postman_collection.json`. Reusing an existing ID causes a conflict.

Delivery is asynchronous. Refresh the registrations endpoint if the first GET returns an empty array. The collected output verifies the student name and ID after consumption. The training broker is temporary and intended for local practice.

[Newman report](newman.txt) · [Execution log](results.txt)

![Captured output](screenshots/results.png)
