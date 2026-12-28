package lab.student;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {
    @Mock JdbcTemplate db;
    @Mock KafkaTemplate<String,String> kafka;
    @InjectMocks StudentService service;

    @Test void publishesAfterInsert() {
        Student student = new Student(1L, "Anu", 1L);
        when(kafka.send("student-events","1","Anu")).thenReturn(CompletableFuture.completedFuture(null));
        assertEquals(student, service.add(student));
        InOrder order = inOrder(db,kafka);
        order.verify(db).update("INSERT INTO students (id, name, departmentId) VALUES (?, ?, ?)",1L,"Anu",1L);
        order.verify(kafka).send("student-events","1","Anu");
    }

    @Test void rejectsEmptyName() {
        var error = assertThrows(ResponseStatusException.class,
            () -> service.add(new Student(1L," ",1L)));
        assertEquals(400, error.getStatusCode().value());
        verifyNoInteractions(kafka);
    }

    @Test void reportsBrokerFailure() {
        when(kafka.send("student-events","1","Anu")).thenReturn(
            CompletableFuture.failedFuture(new RuntimeException("Broker offline")));
        var error = assertThrows(ResponseStatusException.class,
            () -> service.add(new Student(1L,"Anu",1L)));
        assertEquals(503, error.getStatusCode().value());
    }
}
