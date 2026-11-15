# El Constructor · API (Avance 3)

API REST (Spring Boot 4.1.1, Java 17, PostgreSQL 18, JWT HS256) para la app
móvil de la ferretería El Constructor. La consume `el-constructor-app`.

## Requisitos

- JDK 17+ y PostgreSQL local (probado con 18.6) en el puerto `5432`
- Puerto `8080` libre para la API

## Base de datos

Solo una vez, se crean el rol y la base vacía (sin tablas):

```powershell
.\db\crear-bd.ps1
```

El script es idempotente y pide la clave de `postgres` si no está en
`pgpass`. También acepta `-PgPort`, `-AppUser`, `-AppPassword`, `-Database`.

De ahí en adelante **el esquema lo manda el backend** al arrancar:

1. **Flyway** aplica las migraciones de `src/main/resources/db/migration/`
   (tablas, FKs e índices). Lleva el registro en `flyway_schema_history`.
2. **Hibernate** solo valida (`ddl-auto=validate`): si una entidad no calza
   con la BD, la API no arranca.
3. **`DataLoader`** asegura los seeds: 3 usuarios (cliente, staff, admin) y 8 productos (inserta
   solo lo que falta y nunca pisa precio/stock editados). Además corrige la
   URL de las 8 fotos base si cambió la IP LAN.

### Cambiar el esquema

Nunca edites una migración ya aplicada ni borres la base. Crea la siguiente:

```
src/main/resources/db/migration/V2__descripcion_del_cambio.sql
```

Reinicia la API y Flyway aplica solo lo pendiente.

<!-- El puerto 5433 pertenece a otro proyecto en esta máquina; no usar. -->

## Ejecución

```powershell
.\mvnw.cmd package -DskipTests
java -jar target\el-constructor-api-0.0.1-SNAPSHOT.jar
```

Variables de entorno útiles (tienen default de desarrollo):

| Variable                    | Default                                      |
| --------------------------- | -------------------------------------------- |
| `SPRING_DATASOURCE_URL`     | `jdbc:postgresql://localhost:5432/el_constructor` |
| `SPRING_DATASOURCE_USERNAME`| `constructor`                                |
| `SPRING_DATASOURCE_PASSWORD`| `postgres123`                                |
| `APP_IMG_BASE_URL`          | `http://<IP-LAN>:8080/api/img` (fotos nuevas) |
| `JWT_SECRET`                | secreto solo-dev de 24 h de vigencia         |

Importante: si detienes la API con `Ctrl+C`, el jar queda liberado; para
reconstruir con la API corriendo, detén primero el proceso `java.exe`
(de lo contrario `repackage` falla por bloqueo del archivo en Windows).

Fotos de perfil: `POST /usuarios/foto` (multipart campo `file`, JPG/PNG/WEBP,
máx 2 MB) → se guardan en `uploads/img/usuarios/{id}.jpg` (fuera del jar).

## Endpoints (`/api`)

Públicos: `POST /usuarios/login`, `POST /usuarios`, `POST /usuarios/recuperar`,
`GET /productos`, `GET /img/**`. El resto exige `Authorization: Bearer <jwt>`.

| Método | Ruta                      | Rol   | Descripción                              |
| ------ | ------------------------- | ----- | ---------------------------------------- |
| POST   | /usuarios/login           | —     | Login → `{ token, user }` (401 + mensaje)|
| POST   | /usuarios                 | —     | Registro (siempre crea CLIENTE)            |
| POST   | /usuarios/recuperar       | —     | Fija clave nueva con solo el documento   |
| PATCH  | /usuarios/password        | auth  | Cambio de clave propia                   |
| PUT    | /usuarios/perfil          | auth  | Edita nombre propio                      |
| POST   | /usuarios/foto            | auth  | Sube foto de perfil                      |
| GET    | /usuarios/me              | auth  | Perfil del token (valida sesión)         |
| GET    | /usuarios, /usuarios/{id} | ADMIN | Gestión de usuarios                      |
| PATCH  | /usuarios/{id}/rol        | ADMIN | `CLIENTE`/`STAFF`/`ADMIN` (no autodegradarse) |
| PATCH  | /usuarios/{id}/estado     | ADMIN | Borrado lógico (no autodesactivarse)     |
| GET    | /productos?q=&categoria=   | —     | Catálogo (solo activos)                  |
| GET    | /productos?inactivos=true | ADMIN | Catálogo completo                        |
| POST   | /productos                | ADMIN | Alta (201, valida precio/stock)          |
| PUT    | /productos/{id}           | ADMIN | Edición                                  |
| PATCH  | /productos/{id}/estado    | ADMIN | Descontinuar/restaurar                   |
| GET    | /pedidos?userId=          | propio| Historial (CLIENTE solo el suyo)         |
| POST   | /pedidos                  | auth  | Crea pedido (valida stock, total server) |
| GET    | /pedidos/todos            | ADMIN | Todos los pedidos                        |
| PATCH  | /pedidos/{id}/estado      | ADMIN | Todos los estados                        |
| POST   | /pedidos/tienda           | STAFF | Venta de mostrador (canal TIENDA, nace ENTREGADO) |
| GET    | /pedidos/online           | STAFF | Online para preparar/entregar            |
| GET    | /pedidos/recojo/{codigo}  | STAFF | Vista previa por codigo de recojo        |
| POST   | /pedidos/recojo/entregar  | STAFF | Entrega con codigo (online -> ENTREGADO) |
| GET    | /reportes/resumen         | ADMIN | Cifras (sin CANCELADO en ventas)         |
| GET    | /reportes/top-productos   | ADMIN | Ranking por unidades + ingresos          |
| GET    | /reportes/ventas-por-dia  | ADMIN | Serie diaria con ceros                    |
| GET    | /reportes/ventas?canal=&vendedorId= | ADMIN | Ventas filtrables (excluye CANCELADO) |

Errores siempre JSON `{"message": "..."}`: 401 credenciales/token,
403 sin permiso, 404 inexistente, 409 duplicado, 400 validación/negocio.

La autorización por rol es manual en cada controlador (`AuthPrincipal` +
`AccesoDenegadoException`, ver `PedidoController`); `SecurityConfig` solo
separa rutas públicas de autenticadas.

## Pruebas

```powershell
.\mvnw.cmd test        # context-load contra BD real
.\test-smoke.ps1       # 44 checks end-to-end (STAFF, tienda, recojo y ventas); limpia sus datos con psql local
```

`test-smoke.ps1` acepta `-PgHost/-PgPort/-PgUser/-PgPassword/-PgDatabase` si
la BD no está en `localhost:5432/el_constructor`.

## Seeds

`cliente@test.com / 123456` (CLIENTE), `staff@test.com / 123456` (STAFF),
`admin@test.com / admin123` (ADMIN).
Los define `config/DataLoader.java`; no hay seeds en SQL.
Migraciones: `V1__esquema_inicial.sql` + `V2__staff_ventas_recojo.sql` (canal, vendedor,
codigo de recojo, cliente de mostrador).
