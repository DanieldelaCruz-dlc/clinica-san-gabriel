package com.clinica.sangabriel.dto;

import com.clinica.sangabriel.model.Medico;
import java.util.List;

public record PacienteMedicoResponse(
        Integer idMedico,
        String nombres,
        String apellidos,
        String nombreCompleto,
        String cmp,
        String especialidad,
        String horarioSugerido,
        String modalidadSugerida,
        List<String> modalidadesDisponibles) {

    public static PacienteMedicoResponse desde(Medico medico) {
        return new PacienteMedicoResponse(
                medico.getIdMedico(),
                medico.getNombres(),
                medico.getApellidos(),
                medico.getNombres() + " " + medico.getApellidos(),
                medico.getCmp(),
                medico.getEspecialidad().getNombre(),
                "Según disponibilidad de agenda",
                "Presencial",
                List.of("Presencial", "Virtual"));
    }
}
