-- ============================================================
-- V2 — Rol STAFF, venta de tienda y recojo con codigo
-- Se aplica sola al arrancar (Flyway). No editar V1.
-- ============================================================

-- Canal de la venta: ONLINE (cliente) o TIENDA (caja).
ALTER TABLE pedidos ADD COLUMN canal VARCHAR(10) NOT NULL DEFAULT 'ONLINE';

-- Vendedor de la caja (STAFF/ADMIN). NULL en pedidos online.
ALTER TABLE pedidos ADD COLUMN vendedor_id BIGINT REFERENCES usuarios(id);

-- Codigo unico que el cliente muestra para retirar su pedido online.
ALTER TABLE pedidos ADD COLUMN codigo_recojo VARCHAR(12);

-- Nombre libre del cliente de mostrador (sin cuenta).
ALTER TABLE pedidos ADD COLUMN cliente_nombre VARCHAR(120);

-- Las ventas de tienda no tienen usuario registrado.
ALTER TABLE pedidos ALTER COLUMN usuario_id DROP NOT NULL;

CREATE UNIQUE INDEX IF NOT EXISTS ux_pedidos_codigo_recojo
    ON pedidos (codigo_recojo) WHERE codigo_recojo IS NOT NULL;
CREATE INDEX IF NOT EXISTS ix_pedidos_vendedor ON pedidos (vendedor_id);
CREATE INDEX IF NOT EXISTS ix_pedidos_canal ON pedidos (canal);
