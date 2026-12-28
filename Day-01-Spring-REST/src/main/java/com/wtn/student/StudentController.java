package com.wtn.student;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.concurrent.ConcurrentSkipListMap;

@RestController
@RequestMapping("/students")
public class StudentController {
    // In-memory storage for Day 1; MySQL persistence is introduced on Day 2.
    private final ConcurrentSkipListMap<Integer, Student> students = new ConcurrentSkipListMap<>();

    @GetMapping
    public List<Student> getStudents() {
        return List.copyOf(students.values());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Student> getStudent(@PathVariable int id) {
        Student student = students.get(id);
        return student == null ? ResponseEntity.notFound().build() : ResponseEntity.ok(student);
    }

    @PostMapping
    public ResponseEntity<Student> createStudent(@RequestBody Student student) {
        if (student.getStudentId() <= 0) {
            return ResponseEntity.badRequest().build();
        }
        if (students.putIfAbsent(student.getStudentId(), student) != null) {
            return ResponseEntity.status(HttpStatus.CONFLICT).build();
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(student);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Student> updateStudent(@PathVariable int id, @RequestBody Student student) {
        student.setStudentId(id);
        if (students.replace(id, student) == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(student);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteStudent(@PathVariable int id) {
        if (students.remove(id) == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.noContent().build();
    }
}
