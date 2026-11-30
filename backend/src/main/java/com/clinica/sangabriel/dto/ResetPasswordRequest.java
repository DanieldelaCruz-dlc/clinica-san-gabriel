package com.clinica.sangabriel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class ResetPasswordRequest {
    @NotBlank
    @Size(max = 100)
    private String identificador;

    @NotBlank
    @Pattern(regexp = "[0-9]{6}")
    private String codigo;

    @NotBlank
    @Size(min = 8, max = 72)
    private String nuevaPassword;
}
