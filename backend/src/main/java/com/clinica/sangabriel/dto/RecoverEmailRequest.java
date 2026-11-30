package com.clinica.sangabriel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class RecoverEmailRequest {
    @NotBlank
    @Size(max = 100)
    private String correo;
}
