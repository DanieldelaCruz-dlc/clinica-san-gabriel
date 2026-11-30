package com.clinica.sangabriel.dto;

import com.clinica.sangabriel.model.Atencion;
import java.time.LocalDateTime;

public record PacientePortalAtencionResponse(
        Integer idAtencion,
        LocalDateTime fechaAtencion,
        String especialidad,
        String medicoTratante,
        String cmpMedico,
        String signosVitales,
        String diagnostico,
        String tratamientoReceta,
        String observaciones) {

    public static PacientePortalAtencionResponse desde(Atencion atencion) {
        return new PacientePortalAtencionResponse(
                atencion.getIdAtencion(),
                atencion.getFechaHoraAtencion(),
                atencion.getCita().getMedico().getEspecialidad().getNombre(),
                atencion.getCita().getMedico().getNombres() + " "
                        + atencion.getCita().getMedico().getApellidos(),
                atencion.getCita().getMedico().getCmp(),
                atencion.getSignosVitales(),
                atencion.getDiagnostico(),
                atencion.getTratamientoReceta(),
                atencion.getObservaciones());
    }
}
