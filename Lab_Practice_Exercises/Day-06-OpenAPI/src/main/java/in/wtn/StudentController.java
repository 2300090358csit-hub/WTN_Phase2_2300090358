package in.wtn;

import io.swagger.v3.oas.annotations.*;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.ParameterObject;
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

    @Operation(summary = "List students by department, page and sort order")
    @ApiResponse(responseCode = "200", description = "Successful request", useReturnTypeSchema = true)
    @GetMapping
    public Page<Student> list(@RequestParam(required = false) @Parameter(description = "Optional department name") String department,
                              @ParameterObject Pageable page) {
        return department == null ? repository.findAll(page)
                                  : repository.findByDepartment(department, page);
    }

    @Operation(summary = "Find students above the class average")
    @ApiResponse(responseCode = "200", description = "Successful request", useReturnTypeSchema = true)
    @GetMapping("/above-average")
    public List<Student> aboveAverage() {
        return repository.aboveAverage();
    }

    @Operation(summary = "Search by exact name")
    @ApiResponse(responseCode = "200", description = "Successful request", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid parameters or body", content = @io.swagger.v3.oas.annotations.media.Content)
    @GetMapping("/by-name")
    public List<Student> byName(@RequestParam @Parameter(description = "Exact student name") String name) {
        return repository.findByStudentName(name);
    }

    @Operation(summary = "Find scores above a threshold")
    @ApiResponse(responseCode = "200", description = "Successful request", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid parameters or body", content = @io.swagger.v3.oas.annotations.media.Content)
    @GetMapping("/above")
    public List<Student> above(@RequestParam @Parameter(description = "Exclusive lower marks limit") int marks) {
        return repository.findByMarksGreaterThan(marks);
    }

    @Operation(summary = "Read one student")
    @ApiResponse(responseCode = "200", description = "Successful request", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "404", description = "Unknown student ID", content = @io.swagger.v3.oas.annotations.media.Content)
    @GetMapping("/{id}")
    public Student get(@PathVariable @Parameter(description = "Generated student ID") long id) {
        return service.get(id);
    }

    @Operation(summary = "Register a student with a unique email")
    @ApiResponse(responseCode = "201", description = "Student registered", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid parameters or body", content = @io.swagger.v3.oas.annotations.media.Content)
    @ApiResponse(responseCode = "409", description = "Duplicate email", content = @io.swagger.v3.oas.annotations.media.Content)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Student create(@Valid @RequestBody StudentInput input) {
        return service.save(null, input);
    }

    @Operation(summary = "Replace student details")
    @ApiResponse(responseCode = "200", description = "Successful request", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", description = "Invalid parameters or body", content = @io.swagger.v3.oas.annotations.media.Content)
    @ApiResponse(responseCode = "404", description = "Unknown student ID", content = @io.swagger.v3.oas.annotations.media.Content)
    @ApiResponse(responseCode = "409", description = "Duplicate email", content = @io.swagger.v3.oas.annotations.media.Content)
    @PutMapping("/{id}")
    public Student update(@PathVariable @Parameter(description = "Generated student ID") long id, @Valid @RequestBody StudentInput input) {
        return service.save(id, input);
    }

    @Operation(summary = "Delete one student")
    @ApiResponse(responseCode = "204", description = "Deleted without a response body", content = @io.swagger.v3.oas.annotations.media.Content)
    @ApiResponse(responseCode = "404", description = "Unknown student ID", content = @io.swagger.v3.oas.annotations.media.Content)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Parameter(description = "Generated student ID") long id) {
        service.delete(id);
    }
}
