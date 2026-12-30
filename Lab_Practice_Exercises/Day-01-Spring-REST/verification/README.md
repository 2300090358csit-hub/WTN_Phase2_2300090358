# Day 01 · Student REST API verification

The [Spring Boot application](../src/main/java/com/wtn/student) uses in-memory storage. Start a fresh instance from Day-01-Spring-REST with `mvn spring-boot:run`. Use a local practice instance because these tests create, update and delete records.

## Run in Postman

Import [CRUD.postman_collection.json](CRUD.postman_collection.json). Select **Run collection** and keep the requests in order. The collection uses http://localhost:8080 and generates a temporary ID for the run. If creation fails, it stops before updating or deleting anything.

| Operation | Expected result |
|---|---|
| POST /students | 201 with all five student fields |
| GET /students | 200 and the newly created record |
| GET /students/{id} | 200 with the matching ID, name, department, email and marks |
| PUT /students/{id} | 200 and updated fields visible on the next GET |
| DELETE /students/{id} | 204 with an empty body, followed by 404 on lookup |

The tests also check that zero IDs return 400, duplicate IDs return 409 without overwriting data, and missing records cannot be updated or deleted.

## Reproduce from the Day 01 folder

With the server running, run these commands in a second terminal with Node.js and Maven installed.

```sh
mvn test
npx --yes newman@6 run Student-Management.postman_collection.json
npx --yes newman@6 run verification/CRUD.postman_collection.json
```

## Results · 30 December 2026

| Report | Requests | Passed assertions | Failures |
|---|---:|---:|---:|
| [Original Postman collection](original.txt) | 6 | 6 | 0 |
| [Extended Postman collection](extended.txt) | 13 | 21 | 0 |

The [MockMvc integration test](junit.txt) also passed. Both Postman collections ran through Newman against the packaged Spring Boot app.
