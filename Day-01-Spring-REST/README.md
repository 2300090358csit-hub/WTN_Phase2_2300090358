# Day 01 — Spring REST API Fundamentals

A Spring Boot student management API featuring all five required CRUD operations.

## Run

Prerequisites: Java 17 or newer and Maven 3.6+.

```bash
mvn test
mvn spring-boot:run
```

API base URL: http://localhost:8080

| Method | Route | Success status |
|---|---|---|
| POST | /students | 201 Created |
| GET | /students | 200 OK |
| GET | /students/{id} | 200 OK |
| PUT | /students/{id} | 200 OK |
| DELETE | /students/{id} | 204 No Content |

A missing student returns 404. A duplicate ID returns 409; a nonpositive create ID returns 400.

## Postman
Import `Student-Management.postman_collection.json` and run requests in the listed order. The collection contains example JSON and HTTP status assertions. Start the application before running the collection.

Example request body:
```json
{"studentId":101,"studentName":"Ananya","department":"CSE","email":"ananya@example.com","marks":85}
```

The records are stored in memory and reset on restart. MySQL and full validation will be added in later labs.

## Automated tests
`mvn test` runs a MockMvc integration test covering the full CRUD lifecycle and duplicate/missing-record responses.

## Daily submission evidence

- `src/`: complete source code and integration test
- `screenshots/`: execution evidence (pending successful execution)
- `README.md`: objective, run commands, endpoint details and expected output
- `Student-Management.postman_collection.json`: API collection
- GitHub Actions: automates Maven verification after the repository is uploaded.

### Screenshot checklist
1. Application successfully started on port 8080.
2. POST request returning 201 and student details.
3. GET requests returning 200 (all records and an individual record).
4. PUT request returning 200 with the changed marks.
5. DELETE request returning 204, followed by GET returning 404.

### Verification status
Local execution has not yet been verified because access to required Maven
dependencies failed. The Postman collection has not been executed. The screenshot
folder is deliberately not populated with simulated results.
