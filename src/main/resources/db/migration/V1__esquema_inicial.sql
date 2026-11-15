-- ============================================================
-- Ferretería El Constructor — esquema inicial
-- Lo aplica Flyway automáticamente al arrancar el backend.
-- NO se ejecuta a mano y NO se edita una vez aplicado: para un
-- cambio de esquema crea V2__descripcion_del_cambio.sql.
-- ============================================================

-- ---------- Usuarios ----------
CREATE TABLE IF NOT EXISTS usuarios (
    id        BIGSERIAL PRIMARY KEY,
    nombre    VARCHAR(120) NOT NULL,
    documento VARCHAR(120) NOT NULL UNIQUE,   -- acepta correo o DNI
    clave     VARCHAR(120) NOT NULL,          -- demo universitaria (texto plano)
    rol       VARCHAR(20)  NOT NULL,          -- CLIENTE / ADMIN (sin CHECK: se ampliará a STAFF)
    activo    BOOLEAN NOT NULL DEFAULT TRUE,  -- borrado lógico: false = desactivado
    foto      VARCHAR(255)                    -- URL de la foto de perfil (opcional)
);

-- ---------- Productos ----------
CREATE TABLE IF NOT EXISTS productos (
    id        BIGSERIAL PRIMARY KEY,
    nombre    VARCHAR(150) NOT NULL,
    precio    DOUBLE PRECISION NOT NULL,
    stock     INTEGER NOT NULL,
    categoria VARCHAR(60)  NOT NULL,
    imagen    VARCHAR(500),                   -- URL opcional, puede ser NULL
    activo    BOOLEAN NOT NULL DEFAULT TRUE   -- borrado lógico: false = descontinuado
);

-- ---------- Pedidos ----------
CREATE TABLE IF NOT EXISTS pedidos (
    id         BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id),
    total      DOUBLE PRECISION NOT NULL,      -- lo calcula el backend
    estado     VARCHAR(20) NOT NULL,           -- PENDIENTE, etc.
    fecha      TIMESTAMP NOT NULL
);

CREATE TABLE IF NOT EXISTS pedido_items (
    id          BIGSERIAL PRIMARY KEY,
    pedido_id   BIGINT NOT NULL REFERENCES pedidos(id) ON DELETE CASCADE,
    producto_id BIGINT NOT NULL REFERENCES productos(id),
    cantidad    INTEGER NOT NULL,
    precio      DOUBLE PRECISION NOT NULL      -- precio unitario al momento de compra
);

-- ---------- Compatibilidad con BDs creadas antes de Flyway ----------
ALTER TABLE IF EXISTS usuarios ADD COLUMN IF NOT EXISTS foto VARCHAR(255);
ALTER TABLE IF EXISTS usuarios ADD COLUMN IF NOT EXISTS activo BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE IF EXISTS productos ADD COLUMN IF NOT EXISTS activo BOOLEAN NOT NULL DEFAULT TRUE;
