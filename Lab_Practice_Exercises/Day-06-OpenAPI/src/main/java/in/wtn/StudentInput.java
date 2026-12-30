package in.wtn;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.Set;
import jakarta.validation.constraints.*;

public record StudentInput(
    @NotBlank @Schema(example = "Anu") String studentName,
    @NotBlank @Schema(example = "CSIT") String department,
    @NotBlank @Email @Schema(example = "anu@example.org") String email,
    @NotNull @Min(0) @Max(100) @Schema(example = "88") Integer marks,
    @Schema(example = "Guntur") String city,
    Set<@NotBlank String> courses
) {}
