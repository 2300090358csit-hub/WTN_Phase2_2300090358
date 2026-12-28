package in.wtn;

import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByEmail(String email);
    List<Student> findByStudentName(String studentName);
    List<Student> findByMarksGreaterThan(int marks);

    @Query("select s from Student s where s.department.name = ?1")
    Page<Student> findByDepartment(String name, Pageable page);

    @Query("select s from Student s where s.marks > (select avg(t.marks) from Student t)")
    List<Student> aboveAverage();
}
