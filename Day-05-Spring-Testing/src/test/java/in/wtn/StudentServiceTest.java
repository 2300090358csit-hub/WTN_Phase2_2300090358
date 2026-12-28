package in.wtn;

import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {
    @Mock StudentRepository students;
    @Mock Departments departments;
    @Mock Courses courses;
    @InjectMocks StudentService service;
    Student student = new Student();

    @Test void creation() {
        when(departments.findByName("CSIT")).thenReturn(Optional.of(new Department()));
        when(students.save(any(Student.class))).thenAnswer(call -> call.getArgument(0));
        Student saved = service.save(null, new StudentInput("Anu", "CSIT", "anu@example.org",
                                                           88, null, Set.of()));
        assertEquals("Anu", saved.studentName);
        verify(students).save(saved);
    }

    @Test void retrieval() {
        when(students.findById(1L)).thenReturn(Optional.of(student));
        assertSame(student, service.get(1));
        verify(students).findById(1L);
    }

    @Test void missing() {
        when(students.findById(7L)).thenReturn(Optional.empty());
        assertThrows(StudentNotFoundException.class, () -> service.get(7));
    }

    @Test void deletion() {
        when(students.findById(1L)).thenReturn(Optional.of(student));
        service.delete(1);
        verify(students).deleteById(1L);
    }

    @Test void invalidMarks() {
        assertThrows(InvalidMarksException.class, () -> service.save(null,
            new StudentInput("Anu", "CSIT", "anu@example.org", 101, null, null)));
        verifyNoInteractions(students);
    }
}
