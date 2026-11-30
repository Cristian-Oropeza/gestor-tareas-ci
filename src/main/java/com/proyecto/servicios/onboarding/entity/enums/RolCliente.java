package com.proyecto.servicios.onboarding.entity.enums;

/**
 * Roles del sistema. Un CLIENTE se auto-registra y solo opera sus propios recursos.
 * Un ADMIN (alta manual o promocion directa en BD) accede al panel admin y puede
 * ajustar saldos y editar datos de otros clientes.
 */
public enum RolCliente {
    CLIENTE,
    ADMIN
}
