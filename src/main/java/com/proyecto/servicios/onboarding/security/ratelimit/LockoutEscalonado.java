package com.proyecto.servicios.onboarding.security.ratelimit;

/**
 * Helper puro para calcular la duracion del bloqueo segun el nivel de
 * reincidencia. Politica progresiva:
 *   nivel 0 (primer bloqueo)    -> 2  minutos
 *   nivel 1 (segundo)           -> 5  minutos
 *   nivel >= 2 (tercero y mas)  -> 15 minutos
 *
 * Es estatico para poder reutilizarlo desde LockoutService (password) y
 * TotpService (2FA) sin duplicar la logica.
 */
public final class LockoutEscalonado {

    public static final int NIVEL_1_MIN = 2;
    public static final int NIVEL_2_MIN = 5;
    public static final int NIVEL_3_MIN = 15;

    private LockoutEscalonado() {}

    /** Devuelve los minutos que debe durar el proximo bloqueo. */
    public static int minutosParaNivel(short nivelActual) {
        if (nivelActual <= 0) return NIVEL_1_MIN;
        if (nivelActual == 1) return NIVEL_2_MIN;
        return NIVEL_3_MIN;
    }
}
