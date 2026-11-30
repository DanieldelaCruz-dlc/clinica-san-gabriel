package com.clinica.sangabriel.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record RecoveryCodeResponse(String mensaje, String debugCodigo) {}
