package in.wtn;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
public class StudentService {
    private final StudentRepository students;
    private final Departments departments;
    private final Courses courses;

    public StudentService(StudentRepository students, Departments departments, Courses courses) {
        this.departments = departments;
        this.courses = courses;
        this.students = students;
    }

    public Student get(long id) {
        return students.findById(id).orElseThrow(() ->
            new StudentNotFoundException(id));
    }

    public Student save(Long id, StudentInput input) {
        Student student = id == null ? new Student() : get(id);
        if (input.marks() == null || input.marks() < 0 || input.marks() > 100)
            throw new InvalidMarksException();
        if (students.findByEmail(input.email()).filter(s -> !s.studentId.equals(id)).isPresent())
            throw new DuplicateStudentException();
        student.studentName = input.studentName();
        student.email = input.email();
        student.marks = input.marks();
        // Reuse catalog rows across students. Only addresses belong to one student.
        student.department = departments.findByName(input.department()).orElseGet(() -> {
            Department department = new Department();
            department.name = input.department();
            return departments.save(department);
        });
        if (input.city() == null) {
            student.address = null;
        } else {
            if (student.address == null) student.address = new Address();
            student.address.city = input.city();
        }
        student.courses.clear();
        if (input.courses() != null) {
            for (String title : input.courses()) {
                Course course = courses.findByTitle(title).orElseGet(() -> {
                    Course created = new Course();
                    created.title = title;
                    return courses.save(created);
                });
                student.courses.add(course);
            }
        }
        return students.save(student);
    }

    public void delete(long id) {
        get(id);
        students.deleteById(id);
    }
}
