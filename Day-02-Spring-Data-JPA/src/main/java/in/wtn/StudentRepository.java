package in.wtn;

import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByEmail(String email);
    List<Student> findByStudentName(String studentName);
    List<Student> findByMarksGreaterThan(int marks);
    List<Student> findByDepartment(String department);
}
