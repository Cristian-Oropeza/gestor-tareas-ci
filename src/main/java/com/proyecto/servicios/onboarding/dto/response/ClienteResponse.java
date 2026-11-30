package com.proyecto.servicios.onboarding.dto.response;

import com.proyecto.servicios.onboarding.entity.enums.EstadoCivil;
import com.proyecto.servicios.onboarding.entity.enums.Nacionalidad;
import com.proyecto.servicios.onboarding.entity.enums.Ocupacion;
import com.proyecto.servicios.onboarding.entity.enums.RangoIngreso;
import com.proyecto.servicios.onboarding.entity.enums.RolCliente;
import com.proyecto.servicios.onboarding.entity.enums.Sexo;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

public record ClienteResponse(
        Long id,
        String nombre,
        String segundoNombre,
        String apellidoPaterno,
        String apellidoMaterno,
        String nombreCompleto,
        LocalDate fechaNacimiento,
        String curp,
        String rfc,
        Sexo sexo,
        Nacionalidad nacionalidad,
        EstadoCivil estadoCivil,
        String correo,
        String telefonoMovil,
        String telefonoAlterno,
        Ocupacion ocupacion,
        String empresa,
        RangoIngreso rangoIngreso,
        RolCliente rol,
        Boolean activo,
        OffsetDateTime fechaCreacion,
        OffsetDateTime fechaActualizacion,
        DomicilioResponse domicilio,
        List<CuentaResponse> cuentas
) {}
