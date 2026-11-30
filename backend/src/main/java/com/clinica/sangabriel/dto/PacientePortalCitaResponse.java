package com.clinica.sangabriel.dto;

import com.clinica.sangabriel.model.Cita;
import java.time.LocalDate;
import java.time.LocalTime;

public record PacientePortalCitaResponse(
        Integer idCita,
        LocalDate fechaCita,
        LocalTime horaCita,
        String motivoConsulta,
        Cita.EstadoCita estado,
        String modalidad,
        String nombreMedico,
        String cmpMedico,
        String nombreEspecialidad) {

    public static PacientePortalCitaResponse desde(Cita cita) {
        return new PacientePortalCitaResponse(
                cita.getIdCita(),
                cita.getFechaCita(),
                cita.getHoraCita(),
                cita.getMotivoConsulta(),
                cita.getEstado(),
                cita.getModalidad() == null || cita.getModalidad().isBlank()
                        ? "Presencial"
                        : cita.getModalidad(),
                cita.getMedico().getNombres() + " " + cita.getMedico().getApellidos(),
                cita.getMedico().getCmp(),
                cita.getMedico().getEspecialidad().getNombre());
    }
}
