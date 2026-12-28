# Day 8 — Microservices

Use JDK 17 or 21 and Maven 3.9. Start in this day’s folder. Run one day at a time. The H2 databases reset when the applications stop.

Each folder is an independent Spring Boot project. Its controller handles HTTP and its service uses parameterized SQL against a private H2 database. Marks stores student and course IDs without calling other services. Each service can run alone.

| Service | URL | Database |
|---|---|---|
| Student | http://localhost:8081/students | studentdb |
| Course | http://localhost:8082/courses | coursedb |
| Marks | http://localhost:8083/marks | marksdb |

## Run

Build with `mvn clean package`. Run each command below in its own terminal from this folder. Each module keeps Java files beside its own pom.xml and sets its source folder explicitly.

```sh
java -jar student/target/student-1.0.0.jar
java -jar course/target/course-1.0.0.jar
java -jar marks/target/marks-1.0.0.jar
```

## Check the APIs

Import [the collection](Lab.postman_collection.json) into Postman and run in order against fresh databases. Alternatively run `npx newman run Lab.postman_collection.json`. Each group creates a record, lists the records and reads ID 1. The tests check the status and JSON. Reusing an ID returns 409. Restart before repeating the full collection.

[Newman output](newman.txt) · [Verification log](results.txt)

![Execution results](screenshots/results.png)
