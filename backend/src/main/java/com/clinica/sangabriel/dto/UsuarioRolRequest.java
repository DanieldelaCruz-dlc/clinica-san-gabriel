package com.clinica.sangabriel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UsuarioRolRequest(
        @NotBlank
        @Pattern(regexp = "ADMIN|RECEPCION|MEDICO|PACIENTE")
        String rol) {}
