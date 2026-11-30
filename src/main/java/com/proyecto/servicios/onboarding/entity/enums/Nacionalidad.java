package com.proyecto.servicios.onboarding.entity.enums;

/**
 * Catalogo cerrado de nacionalidades. Independiente del pais de domicilio:
 * un colombiano puede vivir en Mexico. Postali no expone nacionalidades,
 * las fijamos a los tres paises que su API soporta + OTRA como salida.
 */
public enum Nacionalidad {
    MEXICANA,
    COLOMBIANA,
    ESPANOLA,
    OTRA
}
