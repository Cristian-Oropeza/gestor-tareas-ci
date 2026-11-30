package com.proyecto.servicios.onboarding.dto.request;

import com.proyecto.servicios.onboarding.entity.enums.PaisDomicilio;
import jakarta.validation.constraints.*;

/**
 * Domicilio del cliente. El codigo postal admite 5 o 6 digitos porque Colombia
 * usa 6; el frontend valida el largo exacto segun el pais seleccionado antes
 * de enviar.
 */
public record DomicilioRequest(
        @NotBlank @Size(min = 2, max = 120) String calle,
        @NotBlank @Size(min = 1, max = 10)  String numeroExterior,
        @Size(max = 10)                     String numeroInterior,
        @NotBlank @Size(min = 2, max = 80)  String colonia,
        @NotBlank @Size(min = 2, max = 80)  String municipio,
        @NotBlank @Size(min = 2, max = 60)  String estado,
        @NotBlank @Pattern(regexp = "^\\d{5,6}$", message = "El codigo postal debe tener 5 o 6 digitos")
        String codigoPostal,
        @NotNull(message = "El pais es obligatorio")
        PaisDomicilio pais
) {}
