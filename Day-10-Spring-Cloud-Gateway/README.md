# Day 10 — Spring Cloud Gateway

Use JDK 17 or 21 and Maven 3.9. Start in this day’s folder. Run one day at a time. The H2 databases reset when the applications stop.

The gateway accepts requests on port 8080. StripPrefix removes /api. Spring Cloud LoadBalancer resolves the service name through Eureka. The marks service still checks student and course IDs using OpenFeign.

| Gateway path | Discovery URI | Direct comparison |
|---|---|---|
| /api/students/1 | lb://student-service | localhost:8081/students/1 |
| /api/courses/1 | lb://course-service | localhost:8082/courses/1 |
| /api/marks/1 | lb://marks-service | localhost:8083/marks/1 |

Direct calls require the client to know each port. The gateway gives clients one base URL and lets service instances move. It adds a network hop and must remain available. The Postman collection uses only gateway URLs. The separate comparison in results.txt checks the JSON returned by direct GET requests.

## Run

Build with `mvn clean package`. Run each command below in its own terminal from this folder. Each module keeps Java files beside its own pom.xml and sets its source folder explicitly.

```sh
java -jar discovery/target/discovery-1.0.0.jar
java -jar student/target/student-1.0.0.jar
java -jar course/target/course-1.0.0.jar
java -jar marks/target/marks-1.0.0.jar
java -jar gateway/target/gateway-1.0.0.jar
```

Start discovery first. Open the [Eureka dashboard](http://localhost:8761/) and wait until all services are UP. Allow a few seconds for the registry to refresh. [Dashboard screenshot](screenshots/eureka.png)

## Check the APIs

Import [the collection](Lab.postman_collection.json) into Postman and run in order against fresh databases. Alternatively run `npx newman run Lab.postman_collection.json`. Each group creates a record, lists the records and reads ID 1. The tests check the status and JSON. Reusing an ID returns 409. Restart before repeating the full collection.

[Newman output](newman.txt) · [Verification log](results.txt)

![Execution results](screenshots/results.png)

Stop the client applications first and the Eureka server last. Stopping them simultaneously can cause a final heartbeat or deregistration warning.
