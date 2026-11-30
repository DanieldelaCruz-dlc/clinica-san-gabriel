package com.clinica.sangabriel.dto;

import com.clinica.sangabriel.model.Cita;
import java.time.LocalDate;
import java.time.LocalTime;

public record PacienteCitaResponse(
        Integer idCita,
        LocalDate fechaCita,
        LocalTime horaCita,
        String especialidad,
        String medico,
        String motivoConsulta,
        Cita.EstadoCita estado) {

    public static PacienteCitaResponse desde(Cita cita) {
        return new PacienteCitaResponse(
                cita.getIdCita(),
                cita.getFechaCita(),
                cita.getHoraCita(),
                cita.getMedico().getEspecialidad().getNombre(),
                cita.getMedico().getNombres() + " " + cita.getMedico().getApellidos(),
                cita.getMotivoConsulta(),
                cita.getEstado());
    }
}
