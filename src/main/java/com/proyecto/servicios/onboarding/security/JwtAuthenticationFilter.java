package com.proyecto.servicios.onboarding.security;

import com.proyecto.servicios.onboarding.entity.enums.RolCliente;
import com.proyecto.servicios.onboarding.security.sesion.SesionService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Filtro JWT: si viene Authorization: Bearer <token> valido y el jti sigue
 * activo server-side, lo pone en el SecurityContext con una authority derivada
 * del claim "rol" (ROLE_CLIENTE / ROLE_ADMIN).
 *
 * Tokens sin rol en el claim se tratan como CLIENTE (compat hacia atras con
 * tokens emitidos antes de la migracion V8).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String HEADER = "Authorization";
    private static final String PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final SesionService sesionService;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String auth = req.getHeader(HEADER);
        if (auth != null && auth.startsWith(PREFIX)) {
            String token = auth.substring(PREFIX.length()).trim();
            try {
                Claims claims = jwtService.validar(token);
                String correo = claims.getSubject();
                String jti = claims.getId();

                if (jti == null || jti.isBlank()) {
                    chain.doFilter(req, res);
                    return;
                }
                if (!sesionService.estaActiva(jti)) {
                    log.debug("JWT con jti revocado o inactivo jti={}", jti);
                    chain.doFilter(req, res);
                    return;
                }
                sesionService.tocarActividad(jti);

                String rolClaim = claims.get(JwtService.CLAIM_ROL, String.class);
                RolCliente rol = parsearRol(rolClaim);
                String authority = "ROLE_" + rol.name();

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                correo, null, List.of(new SimpleGrantedAuthority(authority)));
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (JwtException ex) {
                log.debug("JWT invalido: {}", ex.getMessage());
            }
        }
        chain.doFilter(req, res);
    }

    /** Null, vacio o invalido se mapea a CLIENTE (defensivo, nunca escala privilegios). */
    private RolCliente parsearRol(String raw) {
        if (raw == null || raw.isBlank()) return RolCliente.CLIENTE;
        try {
            return RolCliente.valueOf(raw);
        } catch (IllegalArgumentException ex) {
            log.warn("Rol invalido en JWT: '{}'. Degradando a CLIENTE.", raw);
            return RolCliente.CLIENTE;
        }
    }
}
