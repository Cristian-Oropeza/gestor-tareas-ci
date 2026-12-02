package com.proyecto.servicios.onboarding.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.OffsetDateTime;

@Entity
@Table(name = "usuarios",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_usuarios_cliente", columnNames = "cliente_id"),
                @UniqueConstraint(name = "uk_usuarios_correo",  columnNames = "correo")
        })
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false, foreignKey = @ForeignKey(name = "fk_usuarios_cliente"))
    private Cliente cliente;

    @Column(nullable = false, length = 100)
    private String correo;

    /** Hash BCrypt (60 chars, columna VARCHAR(72) para margen). */
    @Column(nullable = false, length = 72)
    private String password;

    @Column(nullable = false)
    @Builder.Default
    private Boolean activo = Boolean.TRUE;

    /** Contador de intentos fallidos consecutivos (Fase 2A: lockout). */
    @Column(name = "intentos_fallidos", nullable = false)
    @Builder.Default
    private Short intentosFallidos = 0;

    /** Si esta en futuro, la cuenta esta bloqueada hasta esa fecha/hora. */
    @Column(name = "bloqueado_hasta")
    private OffsetDateTime bloqueadoHasta;

    /**
     * Veces consecutivas que la cuenta ha sido bloqueada por intentos fallidos.
     * Se usa para escalar la duracion del bloqueo (2/5/15 min). Un login
     * exitoso lo resetea a 0.
     */
    @Column(name = "nivel_lockout", nullable = false)
    @Builder.Default
    private Short nivelLockout = 0;

    @CreationTimestamp
    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @UpdateTimestamp
    @Column(name = "fecha_actualizacion", nullable = false)
    private OffsetDateTime fechaActualizacion;
}
