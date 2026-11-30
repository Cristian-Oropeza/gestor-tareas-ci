package com.proyecto.servicios.onboarding.entity.enums;

/**
 * Catalogo cerrado de ocupaciones del cliente. Combina 4 estados (sin empleo
 * activo) con 19 profesiones comunes. Si ninguna encaja, OTRO como salida.
 *
 * DISENADOR va sin N tilde porque el enum Java no acepta caracteres fuera de
 * ASCII en su identificador. El label legible vive en el frontend.
 */
public enum Ocupacion {
    // Estados de actividad
    ESTUDIANTE,
    JUBILADO,
    DESEMPLEADO,
    OTRO,

    // Profesiones
    ABOGADO,
    ARQUITECTO,
    CONTADOR,
    DISENADOR,
    MEDICO,
    ENFERMERO,
    PSICOLOGO,
    DENTISTA,
    INGENIERO,
    DESARROLLADOR,
    ADMINISTRADOR,
    MAESTRO,
    PROFESOR,
    CHEF,
    COMERCIANTE,
    VETERINARIO,
    PERIODISTA,
    TECNICO,
    ARTISTA
}
