package lab.marks;

import java.util.*;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.web.bind.annotation.*;

@RestController
public class RegistrationListener {
    private final JdbcTemplate db;

    public RegistrationListener(JdbcTemplate db) {
        this.db = db;
        db.execute("CREATE TABLE IF NOT EXISTS registrations (id BIGINT PRIMARY KEY, name VARCHAR(150) NOT NULL)");
    }

    @KafkaListener(topics = "student-events")
    public void receive(ConsumerRecord<String,String> event) {
        long id = Long.parseLong(event.key());
        db.update("INSERT INTO registrations (id,name) VALUES (?,?) ON DUPLICATE KEY UPDATE name=VALUES(name)", id, event.value());
        System.out.println("student-events received: " + id + " / " + event.value());
    }

    @GetMapping("/marks/notifications")
    public List<String> notifications() {
        return db.query("SELECT id,name FROM registrations ORDER BY id DESC",
            (rs, row) -> "Registration received: " + rs.getString("name") + " (#" + rs.getLong("id") + ")");
    }

    @GetMapping("/marks/registrations")
    public List<Map<String,Object>> registrations() {
        return db.query("SELECT * FROM registrations ORDER BY id",
            (rs, row) -> Map.of("id", rs.getLong("id"), "name", rs.getString("name")));
    }
}
