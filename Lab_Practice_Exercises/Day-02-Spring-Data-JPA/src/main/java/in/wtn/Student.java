package in.wtn;

import jakarta.persistence.*;
import java.util.*;

@Entity
@Table(name = "students_day2")
public class Student {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long studentId;
    public String studentName;
    @Column(unique = true, nullable = false)
    public String email;
    public Integer marks;
    public String department;
}
