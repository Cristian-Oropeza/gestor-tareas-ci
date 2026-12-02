-- ============================================================================
-- V10: Nivel de lockout progresivo
-- ============================================================================
-- Incrementamos "nivel_lockout" cada vez que una cuenta o un usuario_totp
-- rebasa el umbral de intentos. El servicio calcula la duracion del bloqueo
-- en funcion del nivel:
--   nivel 0 -> primer lockout: 2 min
--   nivel 1 -> segundo lockout: 5 min
--   nivel 2+ -> tercero y siguientes: 15 min
-- Un login o verificacion 2FA exitosa resetea el nivel a 0.
-- ============================================================================

ALTER TABLE usuarios
    ADD COLUMN nivel_lockout SMALLINT NOT NULL DEFAULT 0
        CHECK (nivel_lockout >= 0);

ALTER TABLE usuario_totp
    ADD COLUMN nivel_lockout SMALLINT NOT NULL DEFAULT 0
        CHECK (nivel_lockout >= 0);
