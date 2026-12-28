SELECT s.name, c.title, m.score FROM studentdb.students s
JOIN marksdb.marks m ON m.studentId=s.id
JOIN coursedb.courses c ON c.id=m.courseId;
SELECT c.title, ROUND(AVG(m.score),2) AS average_score
FROM coursedb.courses c JOIN marksdb.marks m ON m.courseId=c.id GROUP BY c.id,c.title;
SELECT s.id, r.name FROM studentdb.students s
JOIN marksdb.registrations r ON r.id=s.id;
