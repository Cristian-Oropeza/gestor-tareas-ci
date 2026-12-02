package com.proyecto.servicios.onboarding.service;

import com.proyecto.servicios.onboarding.dto.request.CuentaConsultaRequest;
import com.proyecto.servicios.onboarding.dto.request.CuentaCreateRequest;
import com.proyecto.servicios.onboarding.dto.request.CuentaAbonarRequest;
import com.proyecto.servicios.onboarding.dto.request.CuentaUpdateRequest;
import com.proyecto.servicios.onboarding.dto.response.CuentaResponse;
import org.springframework.data.domain.Page;

public interface CuentaService {
    CuentaResponse crear(CuentaCreateRequest req);
    Page<CuentaResponse> consultar(CuentaConsultaRequest req);
    CuentaResponse actualizarParcial(CuentaUpdateRequest req);

    /**
     * Abona (suma) un monto al saldo de la cuenta. Requiere rol ADMIN y
     * que el codigo TOTP del admin llamador sea valido. Nunca decrementa:
     * decrementos de saldo ocurren solo por transacciones reales.
     */
    CuentaResponse abonar(CuentaAbonarRequest req, String correoAdmin);
}
