package lab.course;

import java.util.*;
import org.springframework.data.domain.Sort;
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
    private final CourseRepository db;

    CourseService(CourseRepository db) {
        this.db = db;
    }

    List<Course> list() {
        return db.findAll(Sort.by("id")).stream().map(CourseRow::dto).toList();
    }

    Course get(long id) {
        return db.findById(id).map(CourseRow::dto)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    Course add(Course item) {
        if (item.id() == null || item.id() <= 0 ||
            item.title() == null || item.title().isBlank() || item.title().length() > 150)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid course data");
        try {
            db.insert(item.id(), item.title());
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "ID already exists");
        }
        return item;
    }
}
