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

    public StudentService(StudentRepository students) {
        this.students = students;
    }

    public Student get(long id) {
        return students.findById(id).orElseThrow(() ->
            new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public Student save(Long id, StudentInput input) {
        Student student = id == null ? new Student() : get(id);
        student.studentName = input.studentName();
        student.email = input.email();
        student.marks = input.marks();
        student.department = input.department();
        return students.save(student);
    }

    public void delete(long id) {
        get(id);
        students.deleteById(id);
    }
}
