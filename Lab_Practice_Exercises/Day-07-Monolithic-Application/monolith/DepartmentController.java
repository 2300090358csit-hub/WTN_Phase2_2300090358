package lab.monolith;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

record Department(Long id, String name) {}

@RestController
@RequestMapping("/departments")
public class DepartmentController {
    private final DepartmentService service;

    public DepartmentController(DepartmentService service) {
        this.service = service;
    }

    @GetMapping
    public List<Department> list() { return service.list(); }

    @GetMapping("/{id}")
    public Department get(@PathVariable long id) { return service.get(id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Department add(@RequestBody Department item) { return service.add(item); }
}

@Service
class DepartmentService {
    private final JdbcTemplate db;

    DepartmentService(JdbcTemplate db) {
        this.db = db;
        db.execute("CREATE TABLE IF NOT EXISTS departments (id BIGINT PRIMARY KEY, name VARCHAR(150) NOT NULL)");
    }

    private Department map(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Department(rs.getLong("id"), rs.getString("name"));
    }

    List<Department> list() {
        return db.query("SELECT * FROM departments ORDER BY id", this::map);
    }

    Department get(long id) {
        return db.query("SELECT * FROM departments WHERE id = ?", this::map, id)
            .stream().findFirst().orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    Department add(Department item) {
        if (item.id() == null || item.id() <= 0 ||
            item.name() == null || item.name().isBlank() || item.name().length() > 150)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid department data");
        try {
            db.update("INSERT INTO departments (id, name) VALUES (?, ?)",
                item.id(), item.name());
        } catch (org.springframework.dao.DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "ID already exists");
        }
        return item;
    }
}
