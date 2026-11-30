package com.clinica.sangabriel.dto;

import java.time.LocalDate;

public record PacientePortalPerfilResponse(
        String nombres,
        String apellidos,
        String tipoDocumento,
        String numeroDocumento,
        LocalDate fechaNacimiento,
        String correo,
        String telefono,
        String direccion,
        String sede,
        String vigencia) {}
