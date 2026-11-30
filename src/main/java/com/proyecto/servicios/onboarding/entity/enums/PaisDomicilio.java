package com.proyecto.servicios.onboarding.entity.enums;

/**
 * Paises soportados para el domicilio. Alineado con los endpoints que la API
 * publica de Postali expone ("/mx", "/co", "/es"): al seleccionar uno, el
 * frontend consulta el endpoint correspondiente y auto-rellena estado,
 * municipio y colonia.
 */
public enum PaisDomicilio {
    MEXICO,
    COLOMBIA,
    ESPANA
}
