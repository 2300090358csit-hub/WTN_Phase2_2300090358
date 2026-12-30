# Day 05 — Spring Testing

StudentServiceTest uses Mockito to isolate creation, retrieval, missing IDs, deletion and invalid marks. StudentApiTest sends MockMvc requests through the full Spring context and checks CRUD, searches, sorting, relationships, validation and error responses.

## Run independently

1. Use JDK 17 or 21, Maven 3.9 and MySQL 8. Run `mysql -u root -p < setup.sql` in a shell that supports redirection, or execute setup.sql in MySQL Workbench.
2. Set DB_USER and DB_PASSWORD to a MySQL account with schema and data privileges on studentdb. DB_URL defaults to jdbc:mysql://localhost:3306/studentdb.
3. Run `mvn spring-boot:run` in this folder. Run only one day at a time on port 8080.
4. Send the two POST requests in [students.http](students.http) once against a fresh table. Use the returned ID in place of 1 for GET, PUT and DELETE. Execute [verify.sql](verify.sql) before deleting to inspect students_day5 in MySQL.
5. Run `mvn test` for isolated H2 tests. They do not modify MySQL.

## API examples

POST /students creates a student (201). GET and PUT /students/{id} return the record (200). DELETE /students/{id} returns 204.

```json
{
  "studentName": "Anu",
  "department": "CSIT",
  "email": "anu@example.org",
  "marks": 88,
  "city": "Guntur",
  "courses": [
    "SQL",
    "Java"
  ]
}
```

- `GET /students`
- `GET /students?department=CSIT`
- `GET /students/by-name?name=Anu`
- `GET /students/above?marks=80`
- `GET /students?page=0&size=5&sort=studentName,asc`
- `GET /students?page=0&size=5&sort=marks,desc`
- `GET /students/above-average`

With marks 88 and 95, the above-average query returns Bina. The marks sort puts Bina first and the name sort puts Anu first.

The negative requests in students.http demonstrate 400, 409 and 404 on a fresh table.

## Execution evidence

[MySQL and Maven output](results.txt) · [Screenshot of captured output](screenshots/results.png)
