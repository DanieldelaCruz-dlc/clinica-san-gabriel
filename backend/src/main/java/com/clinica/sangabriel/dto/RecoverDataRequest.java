package com.clinica.sangabriel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RecoverDataRequest {
    @NotBlank
    @Pattern(regexp = "[0-9]{8}")
    private String numeroDocumento;

    @NotNull
    @PastOrPresent
    private LocalDate fechaNacimiento;
}
