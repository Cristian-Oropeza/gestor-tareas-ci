package com.proyecto.servicios.onboarding.service.impl;

import com.proyecto.servicios.onboarding.dto.request.CuentaConsultaRequest;
import com.proyecto.servicios.onboarding.dto.request.CuentaCreateRequest;
import com.proyecto.servicios.onboarding.dto.request.CuentaAbonarRequest;
import com.proyecto.servicios.onboarding.dto.request.CuentaUpdateRequest;
import com.proyecto.servicios.onboarding.dto.response.CuentaResponse;
import com.proyecto.servicios.onboarding.entity.Cliente;
import com.proyecto.servicios.onboarding.entity.Cuenta;
import com.proyecto.servicios.onboarding.entity.enums.EstatusCuenta;
import com.proyecto.servicios.onboarding.exception.*;
import com.proyecto.servicios.onboarding.mapper.ClienteMapper;
import com.proyecto.servicios.onboarding.repository.ClienteRepository;
import com.proyecto.servicios.onboarding.repository.CuentaRepository;
import com.proyecto.servicios.onboarding.service.CuentaService;
import com.proyecto.servicios.onboarding.security.totp.TotpService;
import com.proyecto.servicios.onboarding.service.NumeroCuentaGenerator;
import com.proyecto.servicios.onboarding.service.PaginacionFactory;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CuentaServiceImpl implements CuentaService {

    private final CuentaRepository cuentaRepository;
    private final TotpService totpService;
    private final ClienteRepository clienteRepository;
    private final NumeroCuentaGenerator generator;
    private final ClienteMapper mapper;
    private final PaginacionFactory paginacionFactory;

    @Value("${app.cuenta.saldo-inicial:0.00}")
    private BigDecimal saldoDefault;

    @Override
    @Transactional
    public CuentaResponse crear(CuentaCreateRequest req) {
        Cliente cliente = clienteRepository.findById(req.clienteId())
                .orElseThrow(() -> ClienteNoEncontradoException.porId(req.clienteId()));
        if (!Boolean.TRUE.equals(cliente.getActivo()))
            throw ValidacionNegocioException.clienteInactivo();
        BigDecimal saldo = req.saldoInicial() != null ? req.saldoInicial() : saldoDefault;
        if (saldo.signum() < 0) throw ValidacionNegocioException.saldoInvalido();

        Cuenta ct = Cuenta.builder()
                .numeroCuenta(generator.generar())
                .cliente(cliente)
                .saldo(saldo)
                .estatus(EstatusCuenta.ACTIVA)
                .build();
        return mapper.aCuentaResponse(cuentaRepository.save(ct));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CuentaResponse> consultar(CuentaConsultaRequest req) {
        // Guard: si el llamador es CLIENTE, forzamos clienteId al propio, ignorando
        // cualquier valor que venga en el body. Si es ADMIN respetamos el filtro
        // (puede ser null para traer todas las cuentas del sistema).
        final Long filtroClienteId;
        if (!llamadorEsAdmin()) {
            String correoLlamador = correoDelLlamador();
            filtroClienteId = correoLlamador == null
                    ? -1L
                    : clienteRepository.findIdByUsuarioCorreo(correoLlamador).orElse(-1L);
        } else {
            filtroClienteId = req.getClienteId();
        }
        Specification<Cuenta> spec = (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (req.getNumeroCuenta() != null && !req.getNumeroCuenta().isBlank())
                ps.add(cb.equal(root.get("numeroCuenta"), req.getNumeroCuenta()));
            if (filtroClienteId != null)
                ps.add(cb.equal(root.get("cliente").get("id"), filtroClienteId));
            if (req.getEstatus() != null)
                ps.add(cb.equal(root.get("estatus"), req.getEstatus()));
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return cuentaRepository.findAll(spec, paginacionFactory.toPageable(req.getPaginacion()))
                .map(mapper::aCuentaResponse);
    }

    @Override
    @Transactional
    public CuentaResponse actualizarParcial(CuentaUpdateRequest req) {
        Cuenta ct = cuentaRepository.findByNumeroCuenta(req.getNumeroCuenta())
                .orElseThrow(() -> CuentaNoEncontradaException.porNumero(req.getNumeroCuenta()));
        if (req.getEstatus() == EstatusCuenta.ACTIVA
                && !Boolean.TRUE.equals(ct.getCliente().getActivo())) {
            throw ValidacionNegocioException.clienteInactivo();
        }
        ct.setEstatus(req.getEstatus());

        // Ajuste de saldo: unicamente rol ADMIN (el panel admin lo usa para la demo).
        // Para un cliente CLIENTE el saldo es inmutable y lanza 403.
        if (req.getSaldo() != null) {
            if (!llamadorEsAdmin()) {
                throw new AccessDeniedException("Solo un ADMIN puede modificar el saldo de una cuenta");
            }
            if (req.getSaldo().signum() < 0) {
                throw ValidacionNegocioException.saldoInvalido();
            }
            ct.setSaldo(req.getSaldo());
        }

        return mapper.aCuentaResponse(cuentaRepository.save(ct));
    }

    /** True cuando el SecurityContext trae la authority ROLE_ADMIN. */
    private boolean llamadorEsAdmin() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) return false;
        for (GrantedAuthority ga : auth.getAuthorities()) {
            if ("ROLE_ADMIN".equals(ga.getAuthority())) return true;
        }
        return false;
    }

    @Override
    @Transactional
    public CuentaResponse abonar(CuentaAbonarRequest req, String correoAdmin) {
        // Doble factor financiero: exigimos codigo TOTP del admin aun habiendo
        // pasado por el filtro @PreAuthorize. El controller inyecta el correo
        // desde el Authentication actual.
        if (correoAdmin == null || correoAdmin.isBlank()) {
            throw new AccessDeniedException("No se pudo identificar al admin llamador");
        }
        if (!totpService.validarCodigo(correoAdmin, req.codigoTotp())) {
            throw new AccessDeniedException("Codigo 2FA invalido");
        }
        Cuenta ct = cuentaRepository.findByNumeroCuenta(req.numeroCuenta())
                .orElseThrow(() -> CuentaNoEncontradaException.porNumero(req.numeroCuenta()));
        if (ct.getEstatus() != EstatusCuenta.ACTIVA) {
            throw ValidacionNegocioException.clienteInactivo();
        }
        java.math.BigDecimal nuevo = ct.getSaldo().add(req.monto());
        ct.setSaldo(nuevo);
        return mapper.aCuentaResponse(cuentaRepository.save(ct));
    }


    private String correoDelLlamador() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        return auth == null ? null : auth.getName();
    }
}
