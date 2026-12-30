# Day 9 — Eureka Discovery

Use JDK 17 or 21 and Maven 3.9. Start in this day’s folder. Run one day at a time. The H2 databases reset when the applications stop.

Eureka registers the three services. When a score is submitted, the marks service looks up the student and course with OpenFeign. Spring Cloud LoadBalancer resolves each logical name through Eureka. An unknown ID produces 404. If a dependency is unavailable, the service returns 503.

```mermaid
flowchart TD
  Client --> M[Marks 8083]
  M --> F[OpenFeign and LoadBalancer]
  F --> S[Student 8081]
  F --> C[Course 8082]
  S --> E[Eureka 8761]
  C --> E
  M --> E
```

## Run

Build with `mvn clean package`. Run each command below in its own terminal from this folder. Each module keeps Java files beside its own pom.xml and sets its source folder explicitly.

```sh
java -jar discovery/target/discovery-1.0.0.jar
java -jar student/target/student-1.0.0.jar
java -jar course/target/course-1.0.0.jar
java -jar marks/target/marks-1.0.0.jar
```

Start discovery first. Open the [Eureka dashboard](http://localhost:8761/) and wait until all services are UP. Allow a few seconds for the registry to refresh. [Dashboard screenshot](screenshots/eureka.png)

## Check the APIs

Import [the collection](Lab.postman_collection.json) into Postman and run in order against fresh databases. Alternatively run `npx newman run Lab.postman_collection.json`. Each group creates a record, lists the records and reads ID 1. The tests check the status and JSON. Reusing an ID returns 409. Restart before repeating the full collection.

[Newman output](newman.txt) · [Verification log](results.txt)

![Execution results](screenshots/results.png)

Stop the client applications first and the Eureka server last. Stopping them simultaneously can cause a final heartbeat or deregistration warning.
