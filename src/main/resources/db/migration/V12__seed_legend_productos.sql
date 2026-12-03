-- ============================================================================
-- V12: Seed de leyendas para los productos ya cargados
-- ============================================================================
-- GestoPago bloqueo la IP del campus donde estudian ~80 personas del mismo
-- proyecto, asi que /catalogo/sincronizar devuelve 0 productos y la columna
-- "legend" se quedo NULL para los 10 productos cargados antes de agregar la
-- columna. Como fix temporal hacemos UPDATE con textos razonables por tipo de
-- servicio para que el comprobante muestre la leyenda sin depender del
-- resync. Cuando GestoPago desbloquee, el proximo sync la sobrescribe con la
-- cadena real del XML.
--
-- Solo tocamos filas donde legend IS NULL para no pisar cualquier valor real
-- que ya este persistido.
-- ============================================================================

-- Recargas de telefonia movil
UPDATE catalogo_productos
   SET legend = 'La recarga es inmediata y no reembolsable. Verifica el numero antes de enviar. Si no recibes la recarga en 5 minutos, consulta con tu operador citando tu numero de autorizacion.'
 WHERE legend IS NULL
   AND id_servicio IN ('TELCEL', 'ATT_MOV', 'ATT', 'MOVISTAR', 'MOVISTAR_MOV', 'UNEFON');

-- Pago de servicios (CFE, agua, telefonia fija, internet, TV)
UPDATE catalogo_productos
   SET legend = 'El pago se refleja en el recibo del servicio en un plazo de 24 a 48 horas habiles. Conserva este comprobante como respaldo. Para dudas comunicate con el proveedor citando tu numero de autorizacion.'
 WHERE legend IS NULL
   AND id_servicio IN ('CFE', 'CFE_PAGO', 'AGUA_CDMX', 'AGUA', 'TELMEX', 'TELMEX_PAGO', 'IZZI', 'IZZI_PAGO', 'MEGACABLE', 'TOTALPLAY');

-- Default para cualquier otro producto sin leyenda especifica
UPDATE catalogo_productos
   SET legend = 'Conserva este comprobante como respaldo de tu operacion. Para cualquier aclaracion, contacta al proveedor del servicio con tu numero de referencia.'
 WHERE legend IS NULL;
