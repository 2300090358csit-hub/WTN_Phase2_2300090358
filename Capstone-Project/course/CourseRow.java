package lab.course;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

@Entity
@Table(name="courses")
class CourseRow {
    @Id Long id;
    String title;

    Course dto() {
        return new Course(id, title);
    }
}

interface CourseRepository extends JpaRepository<CourseRow,Long> {
    // Insert only. A repeated client-supplied ID must never overwrite another record.
    @Transactional
    @Modifying
    @Query(value="INSERT INTO courses (id, title) VALUES (?1, ?2)", nativeQuery=true)
    int insert(Long id, String title);
}
