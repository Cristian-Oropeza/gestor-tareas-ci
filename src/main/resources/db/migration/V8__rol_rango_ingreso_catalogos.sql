-- ============================================================================
-- V8: Rol de usuario, tabulador de ingresos y catalogos cerrados
-- ============================================================================
-- Cambios:
--   1. Nueva columna clientes.rol (CLIENTE / ADMIN) para el panel admin.
--   2. Reemplazo de clientes.ingreso_mensual (NUMERIC) por clientes.rango_ingreso
--      (VARCHAR enum). Migra los datos existentes mapeando los valores numericos
--      a los rangos nuevos.
--   3. Cierra nacionalidad y ocupacion a catalogos enumerados mediante CHECK.
--      Normaliza y mapea los valores existentes antes de aplicar la restriccion.
--   4. Cierra domicilios.pais a (MEXICO, COLOMBIA, ESPANA) y normaliza el default.
--   5. Permite codigo postal de 5 o 6 digitos para soportar Colombia.
--   6. Promueve al usuario con correo 'admin@test.com' a rol ADMIN si existe.
-- ============================================================================

-- 1) ROL ---------------------------------------------------------------------
ALTER TABLE clientes
    ADD COLUMN rol VARCHAR(10) NOT NULL DEFAULT 'CLIENTE'
        CHECK (rol IN ('CLIENTE','ADMIN'));
CREATE INDEX idx_clientes_rol ON clientes (rol);

-- 2) RANGO DE INGRESO --------------------------------------------------------
ALTER TABLE clientes ADD COLUMN rango_ingreso VARCHAR(20);
UPDATE clientes SET rango_ingreso = CASE
    WHEN ingreso_mensual <  5000   THEN 'MENOS_5K'
    WHEN ingreso_mensual < 10000   THEN 'DE_5K_A_10K'
    WHEN ingreso_mensual < 20000   THEN 'DE_10K_A_20K'
    WHEN ingreso_mensual < 50000   THEN 'DE_20K_A_50K'
    WHEN ingreso_mensual < 100000  THEN 'DE_50K_A_100K'
    ELSE 'MAS_100K'
END;
ALTER TABLE clientes
    ALTER COLUMN rango_ingreso SET NOT NULL,
    ADD CONSTRAINT ck_clientes_rango_ingreso CHECK (rango_ingreso IN
        ('MENOS_5K','DE_5K_A_10K','DE_10K_A_20K','DE_20K_A_50K','DE_50K_A_100K','MAS_100K'));
ALTER TABLE clientes DROP CONSTRAINT IF EXISTS ck_clientes_ingreso_positivo;
ALTER TABLE clientes DROP COLUMN ingreso_mensual;

-- 3) NACIONALIDAD Y OCUPACION ------------------------------------------------
UPDATE clientes SET nacionalidad = CASE
    WHEN LOWER(TRIM(nacionalidad)) IN ('mexicana','mexicano','mexico','méxico','mx')          THEN 'MEXICANA'
    WHEN LOWER(TRIM(nacionalidad)) IN ('colombiana','colombiano','colombia','co')             THEN 'COLOMBIANA'
    WHEN LOWER(TRIM(nacionalidad)) IN ('espanola','espanol','española','español','espana','españa','es') THEN 'ESPANOLA'
    ELSE 'OTRA'
END;
ALTER TABLE clientes
    ALTER COLUMN nacionalidad TYPE VARCHAR(15) USING nacionalidad::VARCHAR(15),
    ADD CONSTRAINT ck_clientes_nacionalidad CHECK (nacionalidad IN
        ('MEXICANA','COLOMBIANA','ESPANOLA','OTRA'));

UPDATE clientes SET ocupacion = CASE
    WHEN LOWER(TRIM(ocupacion)) ~ '(empleado|developer|desarrollador|ingenier|contador|analista|gerente)' THEN 'EMPLEADO'
    WHEN LOWER(TRIM(ocupacion)) ~ '(estudiante|alumno)'                           THEN 'ESTUDIANTE'
    WHEN LOWER(TRIM(ocupacion)) ~ '(independiente|freelance|consultor)'           THEN 'INDEPENDIENTE'
    WHEN LOWER(TRIM(ocupacion)) ~ '(empresari|dueño|duena|director)'              THEN 'EMPRESARIO'
    WHEN LOWER(TRIM(ocupacion)) ~ '(jubilad|pensionad|retirad)'                   THEN 'JUBILADO'
    WHEN LOWER(TRIM(ocupacion)) ~ '(hogar|ama de casa|amo de casa)'               THEN 'HOGAR'
    WHEN LOWER(TRIM(ocupacion)) ~ '(desemplead|sin empleo)'                       THEN 'DESEMPLEADO'
    ELSE 'OTRO'
END;
ALTER TABLE clientes
    ALTER COLUMN ocupacion TYPE VARCHAR(15) USING ocupacion::VARCHAR(15),
    ADD CONSTRAINT ck_clientes_ocupacion CHECK (ocupacion IN
        ('EMPLEADO','ESTUDIANTE','INDEPENDIENTE','EMPRESARIO','JUBILADO','HOGAR','DESEMPLEADO','OTRO'));

-- 4) PAIS DEL DOMICILIO ------------------------------------------------------
UPDATE domicilios SET pais = CASE
    WHEN LOWER(TRIM(pais)) IN ('mexico','méxico','mx','mexicana')         THEN 'MEXICO'
    WHEN LOWER(TRIM(pais)) IN ('colombia','co','colombiana')               THEN 'COLOMBIA'
    WHEN LOWER(TRIM(pais)) IN ('espana','españa','es','espanola','española') THEN 'ESPANA'
    ELSE 'MEXICO'
END;
ALTER TABLE domicilios
    ALTER COLUMN pais DROP DEFAULT,
    ALTER COLUMN pais TYPE VARCHAR(10) USING pais::VARCHAR(10),
    ALTER COLUMN pais SET DEFAULT 'MEXICO',
    ADD CONSTRAINT ck_domicilios_pais CHECK (pais IN ('MEXICO','COLOMBIA','ESPANA'));

-- 5) CODIGO POSTAL 5 o 6 DIGITOS --------------------------------------------
ALTER TABLE domicilios DROP CONSTRAINT IF EXISTS ck_domicilios_cp;
ALTER TABLE domicilios
    ALTER COLUMN codigo_postal TYPE VARCHAR(6),
    ADD CONSTRAINT ck_domicilios_cp CHECK (codigo_postal ~ '^[0-9]{5,6}$');

-- 6) PROMOCION DE ADMIN DEMO -------------------------------------------------
-- Si el correo 'admin@test.com' ya existe (fue creado desde /registrar o manual),
-- lo promovemos a ADMIN. No se crea ningun password aqui: el admin lo registra
-- normalmente y esta migracion solo ajusta su rol.
UPDATE clientes
   SET rol = 'ADMIN'
 WHERE id IN (SELECT u.cliente_id FROM usuarios u WHERE u.correo = 'admin@test.com');
