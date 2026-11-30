package com.clinica.sangabriel.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record ReservarCitaPacienteRequest(
        @NotNull @Positive Integer idMedico,
        @NotNull LocalDate fechaCita,
        @NotNull LocalTime horaCita,
        @Size(max = 255) String motivoConsulta) {}
