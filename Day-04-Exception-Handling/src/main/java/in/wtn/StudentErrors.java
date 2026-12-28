package in.wtn;

import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;

class StudentNotFoundException extends RuntimeException {
    StudentNotFoundException(long id) { super("No student with ID " + id); }
}
class DuplicateStudentException extends RuntimeException {
    DuplicateStudentException() { super("Email already registered"); }
}
class InvalidMarksException extends RuntimeException {
    InvalidMarksException() { super("Marks must be between 0 and 100"); }
}

@ControllerAdvice
public class StudentErrors {
    @ExceptionHandler(StudentNotFoundException.class)
    ResponseEntity<?> missing(StudentNotFoundException ex) {
        return ResponseEntity.status(404).body(Map.of("error", ex.getMessage()));
    }

    @ExceptionHandler({DuplicateStudentException.class, DataIntegrityViolationException.class})
    ResponseEntity<?> duplicate(Exception ex) {
        return ResponseEntity.status(409).body(Map.of("error", "Record conflicts with existing data"));
    }

    @ExceptionHandler(InvalidMarksException.class)
    ResponseEntity<?> marks(InvalidMarksException ex) {
        return ResponseEntity.badRequest().body(Map.of("marks", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<?> invalid(MethodArgumentNotValidException ex) {
        Map<String,String> errors = new TreeMap<>();
        ex.getBindingResult().getFieldErrors().forEach(e ->
            errors.put(e.getField(), e.getField().equals("marks")
                ? new InvalidMarksException().getMessage() : e.getDefaultMessage()));
        return ResponseEntity.badRequest().body(errors);
    }
}
