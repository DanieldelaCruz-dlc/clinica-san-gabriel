package com.clinica.sangabriel.dto;

import com.clinica.sangabriel.model.Especialidad;

public record PacienteEspecialidadResponse(Integer idEspecialidad, String nombre, String descripcion) {

    public static PacienteEspecialidadResponse desde(Especialidad especialidad) {
        return new PacienteEspecialidadResponse(
                especialidad.getIdEspecialidad(), especialidad.getNombre(), especialidad.getDescripcion());
    }
}
