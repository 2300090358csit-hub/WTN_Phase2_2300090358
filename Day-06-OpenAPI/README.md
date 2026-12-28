# Day 6 — OpenAPI

Use JDK 17 or 21 and Maven 3.9. Start in this day’s folder. Run one day at a time. The H2 databases reset when the applications stop.

Springdoc generates the OpenAPI contract from the controller annotations, validation rules and request and response types. The student ID is generated on creation.

## Run and explore

1. Run `mvn test` for JUnit, Mockito and MockMvc checks. Start the application with `mvn spring-boot:run`.
2. Open [Swagger UI](http://localhost:8080/swagger-ui/index.html) or the [OpenAPI JSON](http://localhost:8080/v3/api-docs).
3. Expand POST /students, select **Try it out** and **Execute**. Keep the returned studentId for the next requests.
4. List students with GET /students. Try the department filter, page 0 and size 5. Search by name or marks using /students/by-name, /students/above and /students/above-average.
5. Read /students/{id}, use PUT with a new marks value, then DELETE. A second GET returns 404. Duplicate email returns 409 and invalid marks return 400.

[Swagger operations](screenshots/swagger.png) · [Creation response](screenshots/created.png) · [Execution log](results.txt)

![Execution results](screenshots/results.png)
