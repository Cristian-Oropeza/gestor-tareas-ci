package com.proyecto.servicios.onboarding.exception;

import org.springframework.http.HttpStatus;

public class TotpBloqueadoException extends BusinessException {
    public TotpBloqueadoException() { super("2FA bloqueado temporalmente por intentos fallidos"); }
    public TotpBloqueadoException(String mensaje) { super(mensaje); }

    public static TotpBloqueadoException enMinutos(long minutos) {
        long m = Math.max(1, minutos);
        String texto = m == 1
                ? "El 2FA esta bloqueado. Intenta en 1 minuto."
                : "El 2FA esta bloqueado. Intenta en " + m + " minutos.";
        return new TotpBloqueadoException(texto);
    }

    @Override public HttpStatus getStatus() { return HttpStatus.LOCKED; }
    @Override public String getCodigo()     { return "TOTP_BLOQUEADO"; }
}
