package com.clinica.sangabriel.dto;

import java.time.LocalDateTime;

public record UsuarioAdminResponse(
        Long id,
        String username,
        String nombres,
        String apellidos,
        String tipoDocumento,
        String numeroDocumento,
        String correo,
        String telefono,
        String rol,
        Boolean estado,
        LocalDateTime fechaEliminacion) {}
