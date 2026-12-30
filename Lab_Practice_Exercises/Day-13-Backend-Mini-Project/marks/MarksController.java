package lab.marks;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

record Marks(Long id, Long studentId, Long courseId, Integer score) {}

@RestController
@RequestMapping("/marks")
public class MarksController {
    private final MarksService service;

    public MarksController(MarksService service) {
        this.service = service;
    }

    @GetMapping
    public List<Marks> list() { return service.list(); }

    @GetMapping("/{id}")
    public Marks get(@PathVariable long id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Marks add(@RequestBody Marks item) { return service.add(item); }
}

@Service
class MarksService {
    private final JdbcTemplate db;
    private final StudentClient student;
    private final CourseClient course;

    MarksService(JdbcTemplate db, StudentClient student, CourseClient course) {
        this.db = db;
        this.student = student;
        this.course = course;
        db.execute("CREATE TABLE IF NOT EXISTS marks (id BIGINT PRIMARY KEY, studentId BIGINT NOT NULL, courseId BIGINT NOT NULL, score INT NOT NULL)");
    }

    private Marks map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Marks(rs.getLong("id"), rs.getLong("studentId"), rs.getLong("courseId"), rs.getInt("score"));
    }

    List<Marks> list() {
        return db.query("SELECT * FROM marks ORDER BY id", this::map);
    }

    Marks get(long id) {
        return db.query("SELECT * FROM marks WHERE id = ?", this::map, id)
            .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    Marks add(Marks item) {
        if (item.id() == null || item.id() <= 0 ||
            item.studentId() == null || item.studentId() <= 0 ||
            item.courseId() == null || item.courseId() <= 0 ||
            item.score() == null || item.score() < 0 || item.score() > 100)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid marks data");
        try {
            student.get(item.studentId());
            course.get(item.courseId());
        } catch (feign.FeignException ex) {
            if (ex.status() == 404)
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown student or course");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Lookup unavailable");
        }
        try {
            db.update("INSERT INTO marks (id, studentId, courseId, score) VALUES (?, ?, ?, ?)",
                item.id(), item.studentId(), item.courseId(), item.score());
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "ID already exists");
        }
        return item;
    }
}

@org.springframework.cloud.openfeign.FeignClient(name = "student-service")
interface StudentClient {
    @GetMapping("/students/{id}")
    Map<String,Object> get(@PathVariable("id") long id);
}

@org.springframework.cloud.openfeign.FeignClient(name = "course-service")
interface CourseClient {
    @GetMapping("/courses/{id}")
    Map<String,Object> get(@PathVariable("id") long id);
}
