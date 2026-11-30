package com.clinica.sangabriel.dto;

import jakarta.validation.constraints.NotNull;

public record UsuarioEstadoRequest(@NotNull Boolean estado) {}
