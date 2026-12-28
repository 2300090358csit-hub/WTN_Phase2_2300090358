package in.wtn;

import jakarta.persistence.*;
import java.util.*;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "departments")
public class Department {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(unique = true)
    public String name;

    @JsonIgnore
    @OneToMany(mappedBy = "department")
    public List<Student> students = new ArrayList<>();
}
