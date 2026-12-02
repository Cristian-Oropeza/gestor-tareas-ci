package com.proyecto.servicios.onboarding.dto.request;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;

/**
 * Abono (incremento de saldo) a una cuenta. Solo lo puede ejecutar un ADMIN
 * y requiere el codigo TOTP del propio admin como segundo factor para
 * operaciones financieras.
 *
 * El monto debe ser positivo; el servicio aplica saldo = saldo + monto.
 */
public record CuentaAbonarRequest(
        @NotBlank(message = "El numero de cuenta es obligatorio")
        @Pattern(regexp = "^\\d{18}$", message = "El numero de cuenta debe tener 18 digitos")
        String numeroCuenta,

        @NotNull(message = "El monto es obligatorio")
        @DecimalMin(value = "0.01", message = "El monto debe ser mayor a cero")
        @Digits(integer = 13, fraction = 2, message = "El monto debe tener a lo mas 13 enteros y 2 decimales")
        BigDecimal monto,

        @NotBlank(message = "El codigo TOTP del admin es obligatorio")
        @Pattern(regexp = "^([0-9]{6}|[A-Z2-9]{10})$",
                message = "El codigo debe ser 6 digitos o un codigo de respaldo de 10 caracteres")
        String codigoTotp
) {}
