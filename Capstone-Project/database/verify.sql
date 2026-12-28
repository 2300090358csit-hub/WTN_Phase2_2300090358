SELECT s.name, c.title, m.score FROM campus_students.students s
JOIN campus_marks.marks m ON m.studentId=s.id
JOIN campus_courses.courses c ON c.id=m.courseId;
SELECT c.title, ROUND(AVG(m.score),2) AS average_score
FROM campus_courses.courses c JOIN campus_marks.marks m ON m.courseId=c.id GROUP BY c.id,c.title;
SELECT s.id, r.name FROM campus_students.students s
JOIN campus_marks.registrations r ON r.id=s.id;
