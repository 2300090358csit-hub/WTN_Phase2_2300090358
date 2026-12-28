package in.wtn;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "students_day3")
public class Student {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long studentId;
    public String studentName;
    @Column(unique = true, nullable = false)
    public String email;
    public Integer marks;

    @ManyToOne(optional = false)
    public Department department;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    public Address address;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "students_day3_courses",
        joinColumns = @JoinColumn(name = "student_id"),
        inverseJoinColumns = @JoinColumn(name = "course_id"))
    public Set<Course> courses = new LinkedHashSet<>();
}
