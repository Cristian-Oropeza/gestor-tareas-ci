package com.proyecto.servicios.onboarding.dto.response;

import com.proyecto.servicios.onboarding.entity.enums.PaisDomicilio;

public record DomicilioResponse(
        Long id,
        String calle,
        String numeroExterior,
        String numeroInterior,
        String colonia,
        String municipio,
        String estado,
        String codigoPostal,
        PaisDomicilio pais
) {}
