package com.proyecto.servicios.onboarding.repository;

import com.proyecto.servicios.onboarding.entity.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

@Repository
public interface ClienteRepository extends JpaRepository<Cliente, Long>, JpaSpecificationExecutor<Cliente> {
    Optional<Cliente> findByCurp(String curp);
    Optional<Cliente> findByRfc(String rfc);
    Optional<Cliente> findByCorreo(String correo);
    boolean existsByCurp(String curp);
    boolean existsByRfc(String rfc);
    boolean existsByCorreo(String correo);

    /**
     * Devuelve el id del cliente cuyo usuario tiene ese correo. Usado por
     * CuentaServiceImpl para forzar el filtro clienteId cuando el llamador
     * es un CLIENTE (que solo puede ver sus propias cuentas).
     */
    @Query("select c.id from Cliente c join c.usuario u where lower(u.correo) = lower(:correo)")
    Optional<Long> findIdByUsuarioCorreo(String correo);
}
