# Day 11 · Resilience4j circuit breaker

Student Service exposes the course catalog at GET /students/courses. It calls the Course Service over HTTP. The count-based circuit breaker evaluates two calls at a time, opens at a 50% failure rate and waits five seconds. One successful probe in HALF_OPEN closes the circuit. The fallback returns an empty list with a message and fallback=true so clients can distinguish an outage from an empty catalog.

## Run

Use JDK 17 or 21 and Maven 3.9. Run `mvn clean package` from this folder. Each module uses its own pom.xml with Java sources beside it. Start each command in a separate terminal from this day’s folder. Run only one day at a time.

```sh
java -jar course/target/course-1.0.0.jar
java -jar student/target/student-1.0.0.jar
```

Import [the Postman collection](Lab.postman_collection.json) and run it once with unused ID 1, or run `npx newman run Lab.postman_collection.json`. Reusing an existing ID causes a conflict.

## Failure and recovery exercise

1. Run the collection to add Java and make the first successful lookup. GET http://localhost:8081/students/circuit returns CLOSED.
2. Stop Course Service. Immediately call GET http://localhost:8081/students/courses three times. The first failed call fills the two-call window. The next calls return the fallback without contacting Course Service.
3. After six seconds check /students/circuit for HALF_OPEN. This status endpoint does not consume the test call.
4. Restart Course Service. Its H2 store resets, so repeat only POST /courses from the collection. Read /students/courses to confirm Java and CLOSED.

[Newman report](newman.txt) · [Execution log](results.txt)

![Captured output](screenshots/results.png)
