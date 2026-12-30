package in.wtn;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

interface Departments extends JpaRepository<Department, Long> {
    Optional<Department> findByName(String name);
}

interface Courses extends JpaRepository<Course, Long> {
    Optional<Course> findByTitle(String title);
}
