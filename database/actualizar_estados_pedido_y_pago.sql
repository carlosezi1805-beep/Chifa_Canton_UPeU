-- ================================================================
-- CHIFA CANTON 2026 - ACTUALIZAR ESTADOS PARA PANELES INTERNOS
-- Ejecutar UNA SOLA VEZ sobre la base de datos ya creada.
-- Permite que Cocina, Recepción y Repartidor actualicen el flujo.
-- ================================================================

-- 1. Estado del pedido:
-- PENDIENTE      = pedido recibido
-- PREPARANDO     = cocina inició preparación
-- LISTO          = listo para recojo o para asignar/repartir
-- EN_REPARTO     = repartidor aceptó y va en camino
-- EN_CAMINO      = alias permitido para la vista del cliente/repartidor
-- ENTREGADO      = pedido entregado
-- CANCELADO      = pedido cancelado
BEGIN
  EXECUTE IMMEDIATE 'ALTER TABLE PEDIDOS DROP CONSTRAINT CK_PEDIDOS_ESTADO';
EXCEPTION
  WHEN OTHERS THEN NULL;
END;
/

ALTER TABLE PEDIDOS ADD CONSTRAINT CK_PEDIDOS_ESTADO
CHECK (ESTADO IN ('PENDIENTE', 'PREPARANDO', 'LISTO', 'EN_REPARTO', 'EN_CAMINO', 'ENTREGADO', 'CANCELADO'));

-- 2. Estado de pago:
-- Se agrega POR_REGULARIZAR para el panel de Cajero.
BEGIN
  EXECUTE IMMEDIATE 'ALTER TABLE PEDIDOS DROP CONSTRAINT CK_PEDIDOS_ESTADO_PAGO';
EXCEPTION
  WHEN OTHERS THEN NULL;
END;
/

ALTER TABLE PEDIDOS ADD CONSTRAINT CK_PEDIDOS_ESTADO_PAGO
CHECK (ESTADO_PAGO IN ('PENDIENTE', 'PAGADO', 'ANULADO', 'POR_REGULARIZAR'));

COMMIT;
