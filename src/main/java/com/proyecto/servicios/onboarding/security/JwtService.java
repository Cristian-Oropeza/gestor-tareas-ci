package com.proyecto.servicios.onboarding.security;

import com.proyecto.servicios.onboarding.entity.enums.RolCliente;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Service
@Slf4j
public class JwtService {

    /** Default seguro: si falla la resolucion de la env var, se usa este literal. */
    private static final String SECRET_FALLBACK =
            "default-dev-secret-no-usar-en-produccion-nunca-32bytes-1234567890";

    public static final String CLAIM_CLIENTE_ID = "clienteId";
    public static final String CLAIM_ROL = "rol";
    public static final String SCOPE_PRE_AUTH = "2fa-pending";

    @Value("${app.security.jwt.secret:}")
    private String secret;
    @Value("${app.security.jwt.expiration-ms:3600000}")
    private long expirationMs;
    @Value("${app.security.jwt.issuer:onboarding-clientes}")
    private String issuer;

    private SecretKey key;

    @PostConstruct
    void init() {
        if (secret == null || secret.isBlank() || secret.contains("${")) {
            log.warn("JWT secret ausente o mal formado ('{}'); usando fallback de desarrollo. " +
                    "Configura JWT_SECRET en el entorno para produccion.", secret);
            secret = SECRET_FALLBACK;
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            log.warn("JWT secret muy corto ({} bytes). Recomendado >= 32. Se padea a 32.", bytes.length);
        }
        this.key = Keys.hmacShaKeyFor(padTo32(bytes));
        log.info("JwtService inicializado (longitud secret: {} bytes, exp: {} s)",
                Math.max(bytes.length, 32), expirationMs / 1000);
    }

    private byte[] padTo32(byte[] input) {
        if (input.length >= 32) return input;
        byte[] out = new byte[32];
        System.arraycopy(input, 0, out, 0, input.length);
        return out;
    }

    /** Compatibilidad: token con jti aleatorio y rol CLIENTE (legacy, usado en tests). */
    public String generarToken(Long clienteId, String correo) {
        return generarToken(clienteId, correo, java.util.UUID.randomUUID().toString(), RolCliente.CLIENTE);
    }

    /** Compatibilidad previa a Fase 2 panel admin: rol CLIENTE por default. */
    public String generarToken(Long clienteId, String correo, String jti) {
        return generarToken(clienteId, correo, jti, RolCliente.CLIENTE);
    }

    /**
     * Genera un JWT firmado con el jti especifico y el rol del cliente. El jti
     * debe haber sido registrado en sesiones_activas antes de emitir; sin esa
     * ancla server-side el token sera rechazado por el JwtAuthenticationFilter.
     */
    public String generarToken(Long clienteId, String correo, String jti, RolCliente rol) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .id(jti)
                .subject(correo)
                .issuer(issuer)
                .claims(Map.of(
                        CLAIM_CLIENTE_ID, clienteId,
                        CLAIM_ROL, rol == null ? RolCliente.CLIENTE.name() : rol.name()
                ))
                .issuedAt(now)
                .expiration(exp)
                .signWith(key)
                .compact();
    }

    public Claims validar(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }

    public long getExpirationSeconds() { return expirationMs / 1000L; }

    // ====================================================================
    // Pre-auth tokens (etapa 1 del login cuando el usuario tiene 2FA).
    // ====================================================================
    public String generarPreAuthToken(Long clienteId, String correo, long duracionMinutos) {
        Date now = new Date();
        Date exp = new Date(now.getTime() + duracionMinutos * 60_000L);
        return Jwts.builder()
                .subject(correo)
                .issuer(issuer)
                .claims(Map.of(CLAIM_CLIENTE_ID, clienteId, "scope", SCOPE_PRE_AUTH))
                .issuedAt(now)
                .expiration(exp)
                .signWith(key)
                .compact();
    }

    public Claims validarPreAuthToken(String token) {
        Claims claims = validar(token);
        String scope = claims.get("scope", String.class);
        if (!SCOPE_PRE_AUTH.equals(scope)) {
            throw new io.jsonwebtoken.JwtException("El token no es un pre-auth token");
        }
        return claims;
    }
}
