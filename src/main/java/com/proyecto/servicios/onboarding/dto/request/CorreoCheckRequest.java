package com.proyecto.servicios.onboarding.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request minimalista para /clientes/existe-correo. Publico, no revela mas
 * que un boolean (no filtra nombres ni otros datos), y el controller lo
 * expone rate-limited para evitar enumeracion masiva.
 */
public record CorreoCheckRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "El correo no tiene un formato valido")
        @Size(max = 100, message = "El correo no debe exceder 100 caracteres")
        String correo
) {}
