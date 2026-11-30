package com.clinica.sangabriel.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalTime;

public record ReservarCitaPortalRequest(
        @NotNull @Positive Integer idEspecialidad,
        @NotNull @Positive Integer idMedico,
        @NotNull LocalDate fechaCita,
        @NotNull LocalTime horaCita,
        @NotBlank @Pattern(regexp = "Presencial|Virtual") String modalidad,
        @Size(max = 255) String motivoConsulta,
        @NotNull Boolean consentimientoAceptado) {}
