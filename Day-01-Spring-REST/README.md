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
- `screenshots/`: genuine execution evidence from GitHub Actions and Newman
- `README.md`: objective, run commands, endpoint details and expected output
- `Student-Management.postman_collection.json`: API collection
- GitHub Actions: runs Maven verification and the Postman collection through Newman against a live Spring Boot instance.

### Execution results
Verified in GitHub Actions on December 28, 2026.

| Request | Actual HTTP status | Outcome |
|---|---|---|
| POST /students | 201 Created | PASS |
| GET /students | 200 OK | PASS |
| GET /students/101 | 200 OK | PASS |
| PUT /students/101 | 200 OK | PASS |
| DELETE /students/101 | 204 No Content | PASS |
| GET /students/101 after deletion | 404 Not Found | PASS |

- Maven verification: successful.
- Newman (Postman CLI runner): 6 requests and 6 assertions, 0 failures.
- Local Maven downloads were unavailable in the preparation environment, so verification was performed on GitHub Actions.
- Screenshots show captured CI output, not the Postman desktop application.

[Successful workflow run](https://github.com/2300090358csit-hub/WTN-FullStack-Practice/actions/runs/52243200650)

[REST requests screenshot](screenshots/01-rest-api-requests.jpg) | [Test summary screenshot](screenshots/02-postman-test-summary.jpg)
