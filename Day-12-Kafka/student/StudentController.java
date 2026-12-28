package lab.student;

import java.util.*;
import org.springframework.kafka.core.KafkaTemplate;
import java.util.concurrent.*;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

record Student(Long id, String name, Long departmentId) {}

@RestController
@RequestMapping("/students")
public class StudentController {
    private final StudentService service;

    public StudentController(StudentService service) {
        this.service = service;
    }

    @GetMapping
    public List<Student> list() { return service.list(); }

    @GetMapping("/{id}")
    public Student get(@PathVariable long id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Student add(@RequestBody Student item) { return service.add(item); }
}

@Service
class StudentService {
    private final JdbcTemplate db;

    private final KafkaTemplate<String,String> kafka;

    StudentService(JdbcTemplate db, KafkaTemplate<String,String> kafka) {
        this.kafka = kafka;
        this.db = db;
        db.execute("CREATE TABLE IF NOT EXISTS students (id BIGINT PRIMARY KEY, name VARCHAR(150) NOT NULL, departmentId BIGINT NOT NULL)");
    }

    private Student map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Student(rs.getLong("id"), rs.getString("name"), rs.getLong("departmentId"));
    }

    List<Student> list() {
        return db.query("SELECT * FROM students ORDER BY id", this::map);
    }

    Student get(long id) {
        return db.query("SELECT * FROM students WHERE id = ?", this::map, id)
            .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public Student add(Student item) {
        if (item.id() == null || item.id() <= 0 ||
            item.name() == null || item.name().isBlank() || item.name().length() > 150 ||
            item.departmentId() == null || item.departmentId() <= 0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid student data");
        try {
            db.update("INSERT INTO students (id, name, departmentId) VALUES (?, ?, ?)",
                item.id(), item.name(), item.departmentId());
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "ID already exists");
        }
        // The message key identifies the student. The value is their registered name.
        try {
            kafka.send("student-events", item.id().toString(), item.name()).get(12, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Publish interrupted");
        } catch (ExecutionException | TimeoutException | org.springframework.kafka.KafkaException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Registration event unavailable");
        }
        return item;
    }
}
