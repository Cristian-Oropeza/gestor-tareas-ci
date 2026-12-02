-- ============================================================================
-- V11: Leyenda del producto en el catalogo
-- ============================================================================
-- El XML de GestoPago trae por producto un elemento <legend> con CDATA que
-- contiene el texto legal/informativo especifico de ese servicio. Lo usabamos
-- en NADA y se perdia al sincronizar. Esta columna lo persiste para mostrarlo
-- en el comprobante (ticket post-compra, historial y email HTML).
-- ============================================================================

ALTER TABLE catalogo_productos
    ADD COLUMN legend TEXT;
