USE studentdb;
SELECT * FROM students_day3 ORDER BY student_id;
SELECT s.student_name, d.name, a.city, c.title
FROM students_day3 s
JOIN departments d ON d.id=s.department_id
LEFT JOIN addresses a ON a.id=s.address_id
LEFT JOIN students_day3_courses sc ON sc.student_id=s.student_id
LEFT JOIN courses c ON c.id=sc.course_id;
