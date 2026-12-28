# Day 7 — Monolithic Application

Use JDK 17 or 21 and Maven 3.9. Start in this day’s folder. Run one day at a time. The H2 databases reset when the applications stop.

Four modules run inside one Spring Boot process. Each controller delegates to a service. Student registration checks the department. Marks entry checks both student and course before writing to the shared database.

```mermaid
flowchart TD
  Client --> API[REST controllers on port 8080]
  subgraph App[One Spring Boot application]
    API --> Marks
    API --> Student
    API --> Course
    API --> Department
    Marks --> Student
    Marks --> Course
    Student --> Department
    Department --> DB[(Shared H2)]
    Student --> DB
    Course --> DB
    Marks --> DB
  end
```

A monolith uses local method calls and ships as a single deployment. Microservices can be deployed and scaled independently. They need network calls, service discovery and handling for unavailable dependencies. Separate data stores also make cross-service transactions more complex.

## Run

Build with `mvn clean package`. Run each command below in its own terminal from this folder. Each module keeps Java files beside its own pom.xml and sets its source folder explicitly.

```sh
java -jar monolith/target/monolith-1.0.0.jar
```

## Check the APIs

Import [the collection](Lab.postman_collection.json) into Postman and run in order against fresh databases. Alternatively run `npx newman run Lab.postman_collection.json`. Each group creates a record, lists the records and reads ID 1. The tests check the status and JSON. Reusing an ID returns 409. Restart before repeating the full collection.

[Newman output](newman.txt) · [Verification log](results.txt)

![Execution results](screenshots/results.png)
