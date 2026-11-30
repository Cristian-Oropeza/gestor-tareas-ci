-- ============================================================================
-- V9: Catalogo de ocupaciones ampliado (profesiones) + empresa opcional
-- ============================================================================
-- Cambios:
--   1. Ampliar enum de ocupacion de 8 a 23 valores (conservar 4 originales,
--      eliminar EMPLEADO/INDEPENDIENTE/EMPRESARIO/HOGAR, agregar 19 profesiones).
--      Los valores a eliminar se migran a OTRO para preservar integridad.
--   2. Permitir empresa NULL (opcional en el formulario de registro).
-- ============================================================================

-- 1) Migrar valores existentes de ocupacion que ya no estan en el catalogo nuevo
UPDATE clientes SET ocupacion = 'OTRO'
 WHERE ocupacion IN ('EMPLEADO','INDEPENDIENTE','EMPRESARIO','HOGAR');

-- 2) Reemplazar el CHECK con el catalogo nuevo (4 estados + 19 profesiones)
ALTER TABLE clientes DROP CONSTRAINT IF EXISTS ck_clientes_ocupacion;
ALTER TABLE clientes
    ALTER COLUMN ocupacion TYPE VARCHAR(20) USING ocupacion::VARCHAR(20),
    ADD CONSTRAINT ck_clientes_ocupacion CHECK (ocupacion IN (
        'ESTUDIANTE','JUBILADO','DESEMPLEADO','OTRO',
        'ABOGADO','ARQUITECTO','CONTADOR','DISENADOR',
        'MEDICO','ENFERMERO','PSICOLOGO','DENTISTA',
        'INGENIERO','DESARROLLADOR','ADMINISTRADOR','MAESTRO',
        'PROFESOR','CHEF','COMERCIANTE','VETERINARIO',
        'PERIODISTA','TECNICO','ARTISTA'
    ));

-- 3) Empresa opcional. Si un cliente no tiene empresa (desempleado, estudiante
--    sin trabajo, etc.), ahora puede dejarla vacia.
ALTER TABLE clientes ALTER COLUMN empresa DROP NOT NULL;
