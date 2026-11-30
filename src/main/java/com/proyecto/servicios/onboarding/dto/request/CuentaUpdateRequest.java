package com.proyecto.servicios.onboarding.dto.request;

import com.proyecto.servicios.onboarding.entity.enums.EstatusCuenta;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Actualizacion parcial de una cuenta. numeroCuenta es inmutable.
 *
 * - estatus: editable por cualquier rol autenticado dueño de la cuenta (o ADMIN).
 * - saldo:   editable SOLO por rol ADMIN. Si lo envia un cliente CLIENTE,
 *           el service responde 403.
 */
@Getter @Setter @NoArgsConstructor
public class CuentaUpdateRequest {

    @NotBlank(message = "El numero de cuenta es obligatorio")
    @Pattern(regexp = "^\\d{18}$", message = "El numero de cuenta debe tener 18 digitos")
    private String numeroCuenta;

    @NotNull(message = "El estatus es obligatorio")
    private EstatusCuenta estatus;

    @DecimalMin(value = "0.00", message = "El saldo no puede ser negativo")
    @Digits(integer = 13, fraction = 2, message = "El saldo debe tener a lo mas 13 enteros y 2 decimales")
    private BigDecimal saldo;
}
