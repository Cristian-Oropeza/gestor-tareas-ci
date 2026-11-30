package com.proyecto.servicios.onboarding.entity.enums;

/**
 * Tabulador de ingresos mensuales en pesos mexicanos. Reemplaza al antiguo
 * campo numerico ingreso_mensual: evita pedir datos sensibles exactos y
 * alinea con la practica regulatoria mexicana (CNBV usa rangos similares).
 *
 * Los nombres enumerados usan sufijos K (miles) porque son legibles como
 * identificadores Java; el label para UI vive en el frontend.
 */
public enum RangoIngreso {
    MENOS_5K,
    DE_5K_A_10K,
    DE_10K_A_20K,
    DE_20K_A_50K,
    DE_50K_A_100K,
    MAS_100K
}
