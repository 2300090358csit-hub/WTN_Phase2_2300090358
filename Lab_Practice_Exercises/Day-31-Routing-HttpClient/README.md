# Day 31 · Student records

RouterLink drives the menu. RouterOutlet renders home, the directory, a dynamic detail page and registration. HttpClient reads and writes records in MySQL through the REST service.

Use Node.js 22.12+ and npm. Run `npm ci`, then `npm start` for http://localhost:4200. Run `npm run build` for a compiled bundle. The Angular CLI is installed locally.

First start [Day 2](../Day-02-Spring-Data-JPA) on port 8080 with MySQL. The Angular development proxy rewrites /api/students to /students.

[Browser checks](results.txt)

![Execution](screenshots/output.png)
