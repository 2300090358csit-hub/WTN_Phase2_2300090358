package lab.marks;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.jpa.repository.*;
import org.springframework.transaction.annotation.Transactional;

@Entity
@Table(name="marks")
class MarksRow {
    @Id Long id;
    Long studentId;
    Long courseId;
    Integer score;

    Marks dto() {
        return new Marks(id, studentId, courseId, score);
    }
}

interface MarksRepository extends JpaRepository<MarksRow,Long> {
    // Insert only. A repeated client-supplied ID must never overwrite another record.
    @Transactional
    @Modifying
    @Query(value="INSERT INTO marks (id, studentId, courseId, score) VALUES (?1, ?2, ?3, ?4)", nativeQuery=true)
    int insert(Long id, Long studentId, Long courseId, Integer score);
    java.util.List<MarksRow> findByStudentId(Long studentId);
}
