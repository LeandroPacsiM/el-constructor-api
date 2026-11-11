-- ============================================================
-- Ferretería El Constructor — script de base de datos
-- Crea las 4 tablas y carga los datos semilla (2 usuarios + 8 productos).
-- Lo ejecuta Postgres automáticamente al crear el contenedor
-- (ver docker-compose.yml). Es idempotente: se puede correr
-- varias veces sin duplicar datos.
-- ============================================================

-- ---------- Tablas ----------
CREATE TABLE IF NOT EXISTS usuarios (
    id        BIGSERIAL PRIMARY KEY,
    nombre    VARCHAR(120) NOT NULL,
    documento VARCHAR(120) NOT NULL UNIQUE,   -- acepta correo o DNI
    clave     VARCHAR(120) NOT NULL,           -- demo universitaria (texto plano)
    rol       VARCHAR(20)  NOT NULL,           -- CLIENTE o ADMIN
    activo    BOOLEAN NOT NULL DEFAULT TRUE   -- borrado lógico: false = desactivado
);

CREATE TABLE IF NOT EXISTS productos (
    id        BIGSERIAL PRIMARY KEY,
    nombre    VARCHAR(150) NOT NULL,
    precio    DOUBLE PRECISION NOT NULL,
    stock     INTEGER NOT NULL,
    categoria VARCHAR(60)  NOT NULL,
    imagen    VARCHAR(500),             -- URL opcional, puede ser NULL
    activo    BOOLEAN NOT NULL DEFAULT TRUE  -- borrado lógico: false = descontinuado
);

CREATE TABLE IF NOT EXISTS pedidos (
    id         BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT NOT NULL REFERENCES usuarios(id),
    total      DOUBLE PRECISION NOT NULL,      -- lo calcula el backend
    estado     VARCHAR(20) NOT NULL,           -- PENDIENTE, etc.
    fecha      TIMESTAMP NOT NULL
);

-- Foto de perfil (ver §2.8). IF NOT EXISTS para no fallar si ya existe.
ALTER TABLE IF EXISTS usuarios ADD COLUMN IF NOT EXISTS foto VARCHAR(255);
-- Borrado lógico (Fase 1): false = desactivado, no puede iniciar sesión.
ALTER TABLE IF EXISTS usuarios ADD COLUMN IF NOT EXISTS activo BOOLEAN NOT NULL DEFAULT TRUE;

CREATE TABLE IF NOT EXISTS pedido_items (
    id          BIGSERIAL PRIMARY KEY,
    pedido_id   BIGINT NOT NULL REFERENCES pedidos(id) ON DELETE CASCADE,
    producto_id BIGINT NOT NULL REFERENCES productos(id),
    cantidad    INTEGER NOT NULL,
    precio      DOUBLE PRECISION NOT NULL      -- precio unitario al momento de compra
);

-- ---------- Seed: usuarios (igual que el mock del frontend) ----------
INSERT INTO usuarios (nombre, documento, clave, rol) VALUES
    ('Cliente Demo',  'cliente@test.com', '123456',   'CLIENTE'),
    ('Administrador', 'admin@test.com',   'admin123', 'ADMIN')
ON CONFLICT (documento) DO NOTHING;

-- ---------- Seed: 8 productos de ferretería ----------
-- Solo inserta si la tabla está vacía (no duplica).
-- Los 8 productos son los EXACTOS de el-constructor-app/src/data/mockProducts.js
-- (mismo nombre, precio, stock y categoría) para que el modo API y el modo mock coincidan.
-- La foto se sirve desde el propio backend (src/main/resources/static/img/).
-- OJO: la URL lleva la IP LAN actual; si la IP cambia, actualízala aquí y en
-- el-constructor-app/src/config.js (ver BACKEND-GUIA.md §5).
INSERT INTO productos (nombre, precio, stock, categoria, imagen)
SELECT * FROM (VALUES
    ('Cemento Andino 42.5kg',       28.5, 120, 'Cemento',      'http://192.168.18.228:8080/api/img/cemento-andino.jpg'),
    ('Fierro corrugado 1/2" x 9m',  42.0,  80, 'Fierro',       'http://192.168.18.228:8080/api/img/fierro-corrugado.jpg'),
    ('Ladrillo pandereta (millar)', 650.0,  15, 'Ladrillos',    'http://192.168.18.228:8080/api/img/ladrillo-pandereta.jpg'),
    ('Pintura látex blanco 1gl',    68.9,  45, 'Pintura',      'http://192.168.18.228:8080/api/img/pintura-latex.jpg'),
    ('Tubo PVC 4" x 3m',            32.5,  60, 'Tuberías',     'http://192.168.18.228:8080/api/img/tubo-pvc.jpg'),
    ('Codo PVC 4" x 90°',            6.5, 200, 'Tuberías',     'http://192.168.18.228:8080/api/img/codo-pvc.jpg'),
    ('Martillo mango fibra 16oz',   35.0,  30, 'Herramientas', 'http://192.168.18.228:8080/api/img/martillo.jpg'),
    ('Taladro percutor 750W',       289.0,  12, 'Herramientas', 'http://192.168.18.228:8080/api/img/taladro.jpg')
) AS nuevos(nombre, precio, stock, categoria, imagen)
WHERE NOT EXISTS (SELECT 1 FROM productos);
