package com.proyecto.servicios.onboarding.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

public record CorreoCheckResponse(
        @Schema(description = "True si el correo ya esta registrado como cliente o usuario")
        boolean existe
) {}
