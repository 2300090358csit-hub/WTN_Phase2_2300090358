package in.wtn;

import java.util.Set;
import jakarta.validation.constraints.*;

public record StudentInput(
    @NotBlank String studentName,
    @NotBlank String department,
    @NotBlank @Email String email,
    @NotNull @Min(0) @Max(100) Integer marks,
    String city,
    Set<@NotBlank String> courses
) {}
