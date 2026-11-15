# SPEC — Rol STAFF, venta de tienda y recojo con código

**Estado:** aprobado para implementación
**Fecha:** 2026-11-15
**Paquetes:** `el-constructor-api`, `el-constructor-app`
**Fase:** siguiente avance (después de la entrega CLIENTE/ADMIN)

## Resumen para retomar

La app hoy solo tiene CLIENTE y ADMIN. Este spec agrega el rol **STAFF** (caja y
entrega de pedidos online), separa las ventas **TIENDA/ONLINE**, agrega un **código
único de recojo** y adapta la app a **navegador web** para el dueño. Todo sigue
local: API en la PC, PostgreSQL local y web accesible en la misma red. El **PDF de
reportes queda para la fase 6**.

## 1. Alcance

Incluido:

- Rol `STAFF` con caja/venta en tienda y entrega de pedidos online.
- Venta de tienda con vendedor (usuario STAFF/ADMIN autenticado).
- Campo `canal` en pedidos: `TIENDA` u `ONLINE`.
- Código único de recojo para pedidos online.
- Estado `LISTO_PARA_RECOGER` en el flujo online.
- Pantallas STAFF en la app y selector de rol STAFF para el ADMIN.
- Web responsive (catálogo en grilla, caja en dos columnas, formularios centrados).
- Smoke test ampliado y un flow Maestro para caja.

Fuera de alcance de esta fase:

- PDF de reportes y comprobantes (fase 6).
- Despliegue real en la nube (API/BD siguen locales).
- App de escritorio instalable (la PC usa navegador).
- Firma/release del APK para Play Store (fase 6, si se pide).

## 2. Decisiones cerradas

| ID | Decisión |
|----|----------|
| D1 | `LISTO_PARA_RECOGER` se agrega al flujo online entre `EN_PREPARACION` y `ENTREGADO`. |
| D2 | La venta de tienda nace `ENTREGADO`: se cobra y se entrega en el mostrador. |
| D3 | El cliente de mostrador no necesita cuenta; `clienteNombre` es opcional. |
| D4 | `POST /usuarios` deja de aceptar `rol` libre: siempre crea `CLIENTE`. El ADMIN asigna `STAFF`/`ADMIN` con `PATCH /usuarios/{id}/rol`. |
| D5 | STAFF no gestiona productos, usuarios ni reportes; solo caja y recojo. |
| D6 | El comprobante de caja es en pantalla; el PDF queda para la fase 6. |
| D7 | El código de recojo se exige para pasar un pedido online a `ENTREGADO`; STAFF no puede saltarlo con `PATCH /estado`. |
| D8 | `CANCELADO` no repone stock (comportamiento actual); no se cambia en esta fase. |

## 3. Roles y permisos

| Acción | CLIENTE | STAFF | ADMIN |
|--------|---------|-------|-------|
| Ver catálogo público | sí | sí | sí |
| Carrito y pedido online | sí | no | no |
| Ver sus propios pedidos | sí | no | no |
| Ver pedidos online para preparar | no | sí | no |
| Venta de tienda (caja) | no | sí | no |
| Entregar pedido online con código | no | sí | no |
| Ver todos los pedidos | no | no | no (sin UI; el endpoint `/todos` sigue reservado ADMIN) |
| Cambiar estado de pedido | no | solo online, sin `ENTREGADO` directo | no (sin UI) |
| CRUD productos / stock | no | no | sí |
| Usuarios y roles | no | no | sí |
| Reportes / dashboard | no | no | sí |

La autorización se implementa **a mano en cada controlador**, como el resto del
proyecto (`exigirAdmin`, `exigirStaffOAdmin`, `AuthPrincipal`). `SecurityConfig` solo
separa público/autenticado.

## 4. Modelo de datos — migración V2

Archivo: `src/main/resources/db/migration/V2__staff_ventas_recojo.sql`.
No se edita V1.

```sql
ALTER TABLE pedidos ADD COLUMN canal VARCHAR(10) NOT NULL DEFAULT 'ONLINE';
ALTER TABLE pedidos ADD COLUMN vendedor_id BIGINT REFERENCES usuarios(id);
ALTER TABLE pedidos ADD COLUMN codigo_recojo VARCHAR(12);
ALTER TABLE pedidos ADD COLUMN cliente_nombre VARCHAR(120);
ALTER TABLE pedidos ALTER COLUMN usuario_id DROP NOT NULL;

CREATE UNIQUE INDEX ux_pedidos_codigo_recojo
    ON pedidos (codigo_recojo) WHERE codigo_recojo IS NOT NULL;
CREATE INDEX ix_pedidos_vendedor ON pedidos (vendedor_id);
CREATE INDEX ix_pedidos_canal ON pedidos (canal);
```

Notas:

- `estado` es `VARCHAR(20)`; `LISTO_PARA_RECOGER` mide 19, no requiere migrar.
- `usuario_id` pasa a nullable para ventas de mostrador.
- Los pedidos existentes quedan con `canal = 'ONLINE'`.
- No se agrega CHECK a `rol` (se mantiene `VARCHAR(20)`).

## 5. API

### 5.1 Endpoints nuevos

| Método | Ruta | Quién | Body / Query | Respuesta |
|--------|------|-------|--------------|-----------|
| POST | `/pedidos/tienda` | STAFF/ADMIN | `{ items:[{productoId,cantidad}], clienteNombre? }` | 201 `PedidoResponse` (canal `TIENDA`, estado `ENTREGADO`, vendedor = token) |
| GET | `/pedidos/online` | STAFF/ADMIN | `?estado=` opcional | 200 lista de pedidos online |
| GET | `/pedidos/tienda` | STAFF/ADMIN | — | 200 lista de ventas de mostrador |
| GET | `/pedidos/recojo/{codigo}` | STAFF/ADMIN | — | 200 pedido | 404 si no existe |
| POST | `/pedidos/recojo/entregar` | STAFF/ADMIN | `{ codigo }` | 200 pedido `ENTREGADO` | 400 si ya fue entregado/cancelado |
| GET | `/reportes/ventas?canal=&vendedorId=` | ADMIN | filtros opcionales | 200 `{cantidad,total,pedidos}` (excluye CANCELADO) | 400 canal inválido |

### 5.2 Endpoints existentes que cambian

- `POST /pedidos` (online): sigue igual; ahora genera `codigoRecojo` y `canal=ONLINE`.
- `GET /pedidos?userId=`: sin cambios; el cliente ve su código en la respuesta.
- `GET /pedidos/todos`: solo ADMIN; el response incluye canal, vendedor y código.
- `PATCH /pedidos/{id}/estado`: ADMIN sin cambios. STAFF solo pedidos `ONLINE`,
  solo estados `CONFIRMADO`, `EN_PREPARACION`, `LISTO_PARA_RECOGER`; `ENTREGADO`
  solo por el endpoint de código. `CANCELADO` queda para ADMIN.
- `PATCH /usuarios/{id}/rol`: acepta `CLIENTE|STAFF|ADMIN`.
- `POST /usuarios`: ignora el `rol` recibido y crea `CLIENTE`.

### 5.3 Forma de `PedidoResponse`

```json
{
  "id": 12,
  "userId": 3,
  "cliente": "Ana Torres",
  "documento": "ana@test.com",
  "clienteNombre": null,
  "canal": "ONLINE",
  "vendedorId": null,
  "vendedor": null,
  "codigoRecojo": "A7K2Q9",
  "items": [{ "productoId": 1, "cantidad": 2, "precio": 28.5 }],
  "total": 57.0,
  "estado": "PENDIENTE",
  "fecha": "2026-11-15T10:30:00"
}
```

- Para venta TIENDA: `userId`, `cliente` y `documento` son `null`;
  `clienteNombre` puede venir o no; `vendedor` es el STAFF/ADMIN.
- `cliente` se calcula como `usuario.nombre` o `clienteNombre` o `"Consumidor final"`.
- `codigoRecojo` es `null` en ventas TIENDA.

## 6. Máquina de estados

Online (simplificado a pedido del dueño: solo PENDIENTE y ENTREGADO en la UI):

```
PENDIENTE -> ENTREGADO (solo con el código de recojo)
     \-> CANCELADO (solo ADMIN)
```

El backend aún acepta los estados intermedios (`CONFIRMADO`, `EN_PREPARACION`,
`LISTO_PARA_RECOGER`, `ENVIADO`) por compatibilidad, pero la app ya no los muestra
ni los avanza: Recojos filtra solo PENDIENTE/ENTREGADO.

Tienda:

```
ENTREGADO (al crear)
```

`ENVIADO` sigue existiendo para ADMIN (compatibilidad), pero no se ofrece en la UI
de STAFF. `CANCELADO` no repone stock (D8).

## 7. Código de recojo

- 6 caracteres del alfabeto `ABCDEFGHJKLMNPQRSTUVWXYZ23456789` (sin `O/0/I/1`).
- Se genera al crear el pedido online con `SecureRandom`.
- Único por índice parcial; si colisiona, se reintenta hasta 10 veces.
- El cliente lo ve en el detalle de su pedido.
- STAFF/ADMIN lo consultan con `GET /pedidos/recojo/{codigo}` y confirman con
  `POST /pedidos/recojo/entregar`.
- Un código ya entregado no se reutiliza: el índice lo sigue reservando.

## 8. App y navegación

Tabs según rol:

- **CLIENTE:** Catálogo · Carrito · Pedidos · Perfil.
- **STAFF:** Caja · Recojos · Perfil.
- **ADMIN:** Catálogo (= gestión de productos unificada: publicados +
  inhabilitados, crear, editar, stock, descontinuar/restaurar) + Dashboard +
  Reportes (ventas totales / por vendedor / solo online + PDF) + Perfil.
  Usuarios se gestiona desde el Perfil. Sin Caja, sin Recojos, sin pedidos y
  sin comprar.

Pantallas nuevas en `src/screens/staff/`:

- `PosScreen`: búsqueda de productos, cantidades, ticket, total y cobrar.
- `ReceiptScreen` (o modal): folio, fecha, vendedor, items, total y "Nueva venta".
- `PickupsScreen`: online pendientes + ventas de mostrador (nacen ENTREGADO),
  filtro PENDIENTE/ENTREGADO, entrada de código y confirmación.

Cambios en pantallas existentes:

- `OrdersScreen` (cliente): muestra `codigoRecojo` y `canal`; badge para
  `LISTO_PARA_RECOGER`.
- `CartScreen`: al confirmar, muestra el código de recojo antes de volver a Pedidos.
- `UsersScreen` / `UserDetailScreen`: filtro y selector con `STAFF`.
- `OrdersAdminScreen`: canal, vendedor y código; filtros por canal.
- `RoleBadge`: color propio para STAFF.
- `App.js`: tabs por rol; el carrito y Mis pedidos solo aplican a CLIENTE.

## 9. Web / desktop

- Dependencias: `react-dom`, `react-native-web`, `@expo/metro-runtime` con
  `npx expo install`.
- `CorsConfig` debe permitir `PATCH`.
- `uploadFoto` debe mandar `File`/`Blob` en web y no fijar el header multipart a mano.
- Layout: breakpoint 900 px, contenido `maxWidth` 1180 centrado, grilla de catálogo
  2–4 columnas.
- Caja en desktop: dos columnas (búsqueda/resultados | ticket fijo).
- Recojos en desktop: lista + panel de detalle.
- Tabs: en desktop, barra superior o lateral si `tabBarPosition` de bottom-tabs v7
  funciona; si no, shell propio.
- Todo local: `expo start --web` y `expo export --platform web`; la web se sirve en
  la LAN. No hay despliegue en nube en esta fase.

## 10. Criterios de aceptación

Backend (`test-smoke.ps1` ampliado):

- [ ] Login STAFF funciona; STAFF no entra a usuarios/productos/reportes (403).
- [ ] Venta de tienda: 201, canal `TIENDA`, estado `ENTREGADO`, vendedor correcto.
- [ ] Venta de tienda descuenta stock y calcula el total en el backend.
- [ ] Pedido online genera código de 6 caracteres y `canal=ONLINE`.
- [ ] El cliente ve su propio código; otro cliente no ve ese pedido.
- [ ] STAFF lista pedidos online; CLIENTE no puede.
- [ ] Código incorrecto → 404/400; código correcto → `ENTREGADO`.
- [ ] Segundo intento con el mismo código → 400.
- [ ] STAFF no puede poner `ENTREGADO` por `PATCH /estado` (403/400).
- [ ] `POST /usuarios` con `rol=ADMIN` crea CLIENTE (D4).
- [ ] `PATCH /rol` acepta STAFF y sigue impidiendo autodegradarse.
- [ ] La limpieza deja 3 usuarios, 8 productos y 0 pedidos.

App:

- [ ] `npx expo lint` sin salida.
- [ ] `npx expo export --platform web` y `--platform android` terminan bien.
- [ ] Flows Maestro existentes siguen en verde.
- [ ] Flow nuevo de caja STAFF en verde.
- [ ] En navegador: catálogo en grilla, caja usable y sin scroll horizontal.

## 11. Fase 6 (PDF y entrega)

- PDF de reportes (resumen, top productos, ventas por día y por vendedor).
- Comprobante PDF de la venta de tienda.
- Empaquetado final: `expo export --platform web` y APK instalable.
- Guía de entrega para el dueño (sin código ni terminal).

## Changelog

- **2026-11-15:** versión inicial aprobada. Se agregan STAFF, venta de tienda,
  canal, código de recojo, `LISTO_PARA_RECOGER` y base web. PDF a fase 6.
