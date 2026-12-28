package lab.student;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

@Entity
@Table(name="students")
class StudentRow {
    @Id Long id;
    String name;
    Long departmentId;

    Student dto() {
        return new Student(id, name, departmentId);
    }
}

interface StudentRepository extends JpaRepository<StudentRow,Long> {
    // Insert only. A repeated client-supplied ID must never overwrite another record.
    @Transactional
    @Modifying
    @Query(value="INSERT INTO students (id, name, departmentId) VALUES (?1, ?2, ?3)", nativeQuery=true)
    int insert(Long id, String name, Long departmentId);
}
