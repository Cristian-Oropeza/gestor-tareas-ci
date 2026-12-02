package com.proyecto.servicios.onboarding.exception;

import org.springframework.http.HttpStatus;

/** 423 Locked: la cuenta esta bloqueada temporalmente por intentos fallidos. */
public class CuentaBloqueadaException extends BusinessException {
    public CuentaBloqueadaException() {
        super("La cuenta esta bloqueada temporalmente por intentos fallidos");
    }
    public CuentaBloqueadaException(String msg) { super(msg); }

    /**
     * Construye el mensaje con los minutos restantes para que el usuario sepa
     * cuanto esperar ("Tu cuenta esta bloqueada. Intenta en 2 minutos.").
     */
    public static CuentaBloqueadaException enMinutos(long minutos) {
        long m = Math.max(1, minutos);
        String texto = m == 1
                ? "Tu cuenta esta bloqueada. Intenta en 1 minuto."
                : "Tu cuenta esta bloqueada. Intenta en " + m + " minutos.";
        return new CuentaBloqueadaException(texto);
    }

    @Override public HttpStatus getStatus() { return HttpStatus.LOCKED; }
    @Override public String getCodigo()     { return "CUENTA_BLOQUEADA"; }
}
