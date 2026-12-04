-- ============================================================================
-- V13: Leyendas reales por servicio en catalogo_productos
-- ============================================================================
-- V12 puso textos genericos para que la pantalla no quedara vacia mientras
-- GestoPago tuviera bloqueada la IP. V13 reemplaza esos textos (y cualquier
-- NULL) por leyendas realistas y especificas por servicio, con canales de
-- soporte, horarios y aclaraciones de la operacion, imitando el formato del
-- campo <legend> que GestoPago manda en su XML original.
--
-- UPDATE sin filtrar por NULL: queremos sobreescribir V12. Cuando GestoPago
-- desbloquee y corra /catalogo/sincronizar, el valor real del XML pisara
-- estos (p.setLegend(it.getLegend()) solo entra si legend != null).
-- ============================================================================

-- Telcel (recargas)
UPDATE catalogo_productos
   SET legend = 'Recarga Telcel aplicada al numero capturado. Para dudas sobre tu recarga comunicate al *264 desde tu Telcel sin costo o al 800 710 2583. Si no recibes el saldo en 15 minutos revisa que el numero sea Telcel activo. Conserva este comprobante para cualquier aclaracion.'
 WHERE id_servicio = 'TELCEL';

-- AT&T (recargas)
UPDATE catalogo_productos
   SET legend = 'Recarga AT&T aplicada al numero capturado. Soporte al cliente al *611 desde tu AT&T o al 800 288 2020. Si no recibes la recarga en 15 minutos verifica que el numero este activo y sea de AT&T. Conserva este comprobante para cualquier aclaracion.'
 WHERE id_servicio IN ('ATT', 'ATT_MOV');

-- Movistar (recargas)
UPDATE catalogo_productos
   SET legend = 'Recarga Movistar aplicada al numero capturado. Soporte al cliente al *611 desde tu Movistar o al 800 300 0611. Si no recibes la recarga en 15 minutos verifica que el numero sea Movistar activo. Conserva este comprobante para cualquier aclaracion.'
 WHERE id_servicio IN ('MOVISTAR', 'MOVISTAR_MOV');

-- CFE (pago de luz)
UPDATE catalogo_productos
   SET legend = 'Pago aplicado a tu recibo CFE. El pago se refleja en 24 a 72 horas habiles. Para dudas marca 071 desde cualquier telefono o entra a cfe.mx. Conserva este comprobante y tu numero de referencia para cualquier aclaracion con CFE.'
 WHERE id_servicio IN ('CFE', 'CFE_PAGO');

-- Agua (CDMX y variantes)
UPDATE catalogo_productos
   SET legend = 'Pago aplicado a tu recibo del servicio de agua. Se refleja en el sistema del organismo operador en 48 a 72 horas habiles. Para dudas sobre el pago comunicate a Locatel 55 5658 1111 o al organismo de agua de tu ciudad. Conserva este comprobante como respaldo.'
 WHERE id_servicio IN ('AGUA', 'AGUA_CDMX');

-- Telmex (pago linea / internet fijo)
UPDATE catalogo_productos
   SET legend = 'Pago aplicado a tu linea Telmex. Se refleja en 24 a 48 horas habiles. Soporte las 24 horas al 800 123 2222 o desde tu Telmex marcando 050. Conserva este comprobante con tu numero de referencia para cualquier aclaracion.'
 WHERE id_servicio IN ('TELMEX', 'TELMEX_PAGO');

-- Izzi (TV, internet, telefono)
UPDATE catalogo_productos
   SET legend = 'Pago aplicado a tu cuenta izzi. Se refleja en 24 a 48 horas habiles y evita suspensiones del servicio. Para dudas comunicate al 55 4445 4445 o entra a izzi.mx. Conserva este comprobante para cualquier aclaracion.'
 WHERE id_servicio IN ('IZZI', 'IZZI_PAGO');

-- Megacable
UPDATE catalogo_productos
   SET legend = 'Pago aplicado a tu cuenta Megacable. Se refleja en 24 a 48 horas habiles. Soporte al 800 822 5425 o en megacable.com.mx. Conserva este comprobante con tu numero de referencia para cualquier aclaracion.'
 WHERE id_servicio = 'MEGACABLE';

-- Totalplay
UPDATE catalogo_productos
   SET legend = 'Pago aplicado a tu cuenta Totalplay. Se refleja en 24 a 48 horas habiles y evita cortes del servicio. Soporte al 800 510 0510 o en totalplay.com.mx. Conserva este comprobante con tu numero de referencia.'
 WHERE id_servicio = 'TOTALPLAY';

-- Unefon (recargas)
UPDATE catalogo_productos
   SET legend = 'Recarga Unefon aplicada al numero capturado. Soporte al cliente al *444 o al 800 100 4444. Si no recibes la recarga en 15 minutos verifica que el numero sea Unefon activo. Conserva este comprobante para cualquier aclaracion.'
 WHERE id_servicio = 'UNEFON';

-- Fallback para cualquier otro servicio que no listamos arriba
UPDATE catalogo_productos
   SET legend = 'Operacion aplicada al servicio ' || id_servicio || '. Para dudas o aclaraciones contacta directamente al proveedor del servicio citando tu numero de autorizacion y tu numero de referencia. Conserva este comprobante como respaldo de tu pago.'
 WHERE legend IS NULL
    OR legend LIKE 'Conserva este comprobante como respaldo%'
    OR legend LIKE 'La recarga es inmediata%'
    OR legend LIKE 'El pago se refleja en el recibo%';
