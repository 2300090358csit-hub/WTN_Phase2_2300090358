# Architecture and evaluation

## System design

```mermaid
flowchart TD
  UI[React portal] --> GW[Spring Cloud Gateway 8080]
  GW -->|JWT| S[Student 8081]
  GW -->|JWT| C[Course 8082]
  GW -->|JWT| M[Marks 8083]
  GW -. lookup .-> E[Eureka 8761]
  S -. registers .-> E
  C -. registers .-> E
  M -. registers .-> E
  S -->|Resilience4j| C
  M -->|OpenFeign| S
  M -->|OpenFeign| C
  S --> K[Kafka student-events]
  K --> M
  S --> SD[(campus_students)]
  C --> CD[(campus_courses)]
  M --> MD[(campus_marks)]
```

The gateway issues a 15-minute JWT after checking an environment-configured password with BCrypt. React retains it in memory and sends it in the Authorization header. Signing out clears the UI state. A copied token remains usable until expiry. Both the gateway and the data services validate the signature, issuer and expiry. Spring Security enforces roles at the services. Marks forwards the caller's token for reference checks. The catalog uses COURSE_URL, defaulting to localhost:8082.

### Data model

| Schema and table | Key | Data |
|---|---|---|
| campus_students.students | id | name, departmentId |
| campus_courses.courses | id | title |
| campus_marks.marks | id | studentId, courseId, score from 0 to 100 |
| campus_marks.registrations | id | Name received from a registration event |

Spring Data JPA reads entities and executes insert-only queries. Cross-service IDs are checked through Feign instead of shared database constraints. The consumer upserts the ID and name through JDBC so duplicate deliveries do not create multiple registration rows.

### API reference

All paths below use the gateway prefix /api. Successful creation returns 201. Reads return 200. Use the collection for JSON bodies and exact response assertions.

| Method and path | Permission and purpose |
|---|---|
| POST /login | Username and password, returns token and role |
| GET /students and /students/{id} | Admin and Faculty directory |
| POST /students | Admin only, publishes student-events keyed by ID |
| GET /students/courses | All roles, catalog with fallback |
| GET /students/circuit | Staff, current breaker state |
| GET /courses and /courses/{id} | All authenticated users |
| POST /courses | Admin or Faculty creates a course |
| GET /marks and /marks/{id} | Admin or Faculty views grades |
| POST /marks | Staff enters a validated grade |
| GET /marks/mine | Student only, filtered by signed student ID |
| GET /marks/registrations and /marks/notifications | Staff checks consumed events and notifications |

### Live demonstration

1. After the Postman run, sign in as admin. Try submitting a blank form. Register Meera Das with ID 2, department 1. Open Notifications and refresh if consumption is still pending.
2. Sign in as faculty. Add course 2, Data Science. Under Marks, enter ID 2, student 2 and course 2. Try 105, then save 86. The invalid value is rejected.
3. Sign in as student. The dashboard shows student 1's Java score of 91. Check that 86 is absent. Open Course catalog to see both offerings.
4. As admin open the catalog to establish a successful call. Stop Course Service and refresh the catalog three times. With two samples and a 50% threshold the breaker opens. Wait six seconds and read /students/circuit with the staff token. Restart Course Service, wait for it to accept requests and refresh the catalog. One successful probe closes the circuit.

### Testing, debugging and AI-assisted review

- The StudentService JUnit and Mockito tests check validation, insertion before event publication and failed delivery. The API collection covers unauthenticated requests, bad credentials, role denial, missing references, duplicate IDs and invalid scores.
- A 401 usually means an expired or invalid token. Sign in again and check that each service received the same key. A 403 means the role lacks permission. If a valid route returns 503 at startup, check Eureka registration and wait for the client cache to refresh. If notifications lag, check that both services use the same broker address.
- The service validates the student before insert and waits for Kafka acknowledgement. A database rollback after publication can leave an orphan event. A transactional outbox with idempotent consumption would reduce this risk. For production, use a managed identity provider, TLS, isolated database credentials, durable replicated Kafka, login throttling and individual student accounts.
- AI assistance was used to generate API cases, explain the request flow, diagnose build and integration issues, and review the service design. The accompanying logs document the executed checks.
