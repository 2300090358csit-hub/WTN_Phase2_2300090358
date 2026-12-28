# Campus records · Full-stack capstone

A department needs to register students, publish courses and record marks without giving every user access to the whole grade book. This application gives administrators, teaching staff and one sample student different views of the same MySQL data.

[Repository](https://github.com/2300090358csit-hub/WTN-FullStack-Practice) · [Recorded walkthrough](demo.mp4) · [Architecture, API and review](documentation/Guide.md) · [Postman collection](Campus.postman_collection.json)

![Admin directory](screenshots/dashboard.png)

## Run locally

Use a fresh MySQL 8 instance, JDK 17 or 21, Maven 3.9 and Node.js 22.12 or newer. Stop other labs using ports 8080–8083 and 8761. Keep the lab on a trusted development machine.

1. Execute [database/setup.sql](database/setup.sql) with a schema administrator. Give a local lab user SELECT, INSERT, UPDATE and CREATE on campus_students, campus_courses and campus_marks. Export DB_USER and DB_PASSWORD in the data service terminals.
2. Generate a new random key using `openssl rand -base64 32`. Set JWT_KEY to the same output for gateway, student, course and marks. Set ADMIN_PASSWORD, FACULTY_PASSWORD and STUDENT_PASSWORD in the gateway terminal to distinct local passwords of at least 12 characters. Do not commit these values.
3. Run `mvn clean package` here. This builds all six backend modules and runs the Student Service tests.
4. In separate terminals run the commands below from this folder. Start discovery and broker first. Copy the broker's printed KAFKA_BOOTSTRAP address into the student and marks environments before starting those two services. The broker is a local, single-node KRaft lab instance and creates student-events. Use a new address each time it restarts.

```sh
java -jar discovery/target/discovery-1.0.0.jar
java -jar broker/target/broker-1.0.0.jar
java -jar course/target/course-1.0.0.jar
java -jar student/target/student-1.0.0.jar
java -jar marks/target/marks-1.0.0.jar
java -jar gateway/target/gateway-1.0.0.jar
```

5. Check [Eureka](http://localhost:8761/) for four UP clients and allow the registry to refresh. From frontend run `npm ci` then `npm run dev`. Open the URL Vite prints. It proxies /api to port 8080.
6. Import the Postman collection. Set the three password variables locally with the same uppercase names as in step 2. Run it once with unused IDs 1 and 99999. The collection creates Anu, Java and score 91. The login tests keep the token in collection-run memory. A second run against the same database will encounter duplicate IDs.
7. Follow [the live demonstration](documentation/Guide.md) using ID 2. Run [database/verify.sql](database/verify.sql) to compare stored results. Stop the gateway and data services before stopping Kafka and Eureka.

## Evidence

- [API checks](newman.txt) and [JUnit results](junit.txt)
- [Frontend checks and SQL output](results.txt) and [course outage and recovery](outage.txt)
- [Eureka](screenshots/eureka.png), [login](screenshots/login.png), [registration](screenshots/registration.png), [courses](screenshots/courses.png), [marks](screenshots/marks.png), [notifications](screenshots/notifications.png) and [student view](screenshots/student.png)

The walkthrough is a silent sequence of captured browser screens. This is a local teaching project with three environment-configured accounts. The student account is mapped to ID 1. It has no self-service account provisioning or production identity provider.
