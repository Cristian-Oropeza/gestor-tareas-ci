package com.proyecto.servicios.onboarding.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.proyecto.servicios.onboarding.security.ratelimit.RateLimitFilter;
import com.proyecto.servicios.onboarding.dto.response.GenericResponse;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.security.web.header.writers.XXssProtectionHeaderWriter;

/**
 * SecurityConfig. @EnableMethodSecurity habilita @PreAuthorize("hasRole('ADMIN')")
 * en los controllers del panel admin (clientes/baja, cuentas/crear, catalogo/sincronizar).
 */
@Configuration
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    private final RateLimitFilter rateLimitFilter;
    private final ObjectMapper objectMapper;

    @Value("${app.security.jwt.enabled:false}")
    private boolean jwtEnabled;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> {})
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            .headers(h -> h
                .contentTypeOptions(ct -> {})
                .frameOptions(f -> f.deny())
                .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000))
                .referrerPolicy(r -> r.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                .xssProtection(xss -> xss.headerValue(XXssProtectionHeaderWriter.HeaderValue.ENABLED_MODE_BLOCK))
            )

            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, authEx) -> escribirError(
                        res, HttpServletResponse.SC_UNAUTHORIZED, "Autenticacion requerida"))
                .accessDeniedHandler((req, res, deniedEx) -> escribirError(
                        res, HttpServletResponse.SC_FORBIDDEN, "No tiene permisos para este recurso"))
            )

            .addFilterBefore(rateLimitFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        if (jwtEnabled) {
            http.authorizeHttpRequests(auth -> auth
                    .requestMatchers(
                            "/swagger-ui/**", "/swagger-ui.html",
                            "/api-docs/**", "/v3/api-docs/**",
                            "/actuator/health",
                            "/error"
                    ).permitAll()
                    .requestMatchers(
                            "/api/v1/auth/2fa/setup",
                            "/api/v1/auth/2fa/activar",
                            "/api/v1/auth/2fa/desactivar",
                            "/api/v1/auth/2fa/status"
                    ).authenticated()
                    .requestMatchers("/api/v1/auth/**").permitAll()
                    .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/clientes/registrar").permitAll()
                    // Check de duplicado de correo durante el registro (publico, rate-limited)
                    .requestMatchers(org.springframework.http.HttpMethod.POST, "/api/v1/clientes/existe-correo").permitAll()
                    .anyRequest().authenticated()
            );
        } else {
            http.authorizeHttpRequests(auth -> auth.anyRequest().permitAll());
        }
        return http.build();
    }

    private void escribirError(HttpServletResponse res, int status, String mensaje) throws java.io.IOException {
        GenericResponse body = GenericResponse.builder().codigo(status).mensaje(mensaje).build();
        res.setStatus(status);
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        res.getWriter().write(objectMapper.writeValueAsString(body));
    }
}
