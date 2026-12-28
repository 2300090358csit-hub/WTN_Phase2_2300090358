package lab.monolith;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

record Course(Long id, String title) {}

@RestController
@RequestMapping("/courses")
public class CourseController {
    private final CourseService service;

    public CourseController(CourseService service) {
        this.service = service;
    }

    @GetMapping
    public List<Course> list() { return service.list(); }

    @GetMapping("/{id}")
    public Course get(@PathVariable long id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Course add(@RequestBody Course item) { return service.add(item); }
}

@Service
class CourseService {
    private final JdbcTemplate db;

    CourseService(JdbcTemplate db) {
        this.db = db;
        db.execute("CREATE TABLE IF NOT EXISTS courses (id BIGINT PRIMARY KEY, title VARCHAR(150) NOT NULL)");
    }

    private Course map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Course(rs.getLong("id"), rs.getString("title"));
    }

    List<Course> list() {
        return db.query("SELECT * FROM courses ORDER BY id", this::map);
    }

    Course get(long id) {
        return db.query("SELECT * FROM courses WHERE id = ?", this::map, id)
            .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    Course add(Course item) {
        if (item.id() == null || item.id() <= 0 ||
            item.title() == null || item.title().isBlank() || item.title().length() > 150)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid course data");
        try {
            db.update("INSERT INTO courses (id, title) VALUES (?, ?)",
                item.id(), item.title());
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "ID already exists");
        }
        return item;
    }
}
