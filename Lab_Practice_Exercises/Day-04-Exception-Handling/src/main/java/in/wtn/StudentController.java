package in.wtn;

import jakarta.validation.Valid;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/students")
public class StudentController {
    private final StudentService service;
    private final StudentRepository repository;

    public StudentController(StudentService service, StudentRepository repository) {
        this.service = service;
        this.repository = repository;
    }

    @GetMapping
    public Page<Student> list(@RequestParam(required = false) String department,
                              Pageable page) {
        return department == null ? repository.findAll(page)
                                  : repository.findByDepartment(department, page);
    }

    @GetMapping("/above-average")
    public List<Student> aboveAverage() {
        return repository.aboveAverage();
    }

    @GetMapping("/by-name")
    public List<Student> byName(@RequestParam String name) {
        return repository.findByStudentName(name);
    }

    @GetMapping("/above")
    public List<Student> above(@RequestParam int marks) {
        return repository.findByMarksGreaterThan(marks);
    }

    @GetMapping("/{id}")
    public Student get(@PathVariable long id) {
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Student create(@Valid @RequestBody StudentInput input) {
        return service.save(null, input);
    }

    @PutMapping("/{id}")
    public Student update(@PathVariable long id, @Valid @RequestBody StudentInput input) {
        return service.save(id, input);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        service.delete(id);
    }
}
