# El Constructor · API (Avance 3)

API REST (Spring Boot 4.1.1, Java 17, PostgreSQL 16, JWT HS256) para la app
móvil de la ferretería El Constructor. La consume `el-constructor-app`.

## Requisitos

- JDK 17+ y Docker Desktop
- Puerto `5433` libre en el host para Postgres, puerto `8080` para la API

## Base de datos

```powershell
docker compose up -d   # crea el-constructor-db (Postgres 16) en 5433
```

El script `db/init.sql` crea el esquema y seeds idempotentes: 2 usuarios y
8 productos. OJO: `spring.jpa.hibernate.ddl-auto=validate`, Hibernate NO
migra nada; todo cambio de entidad exige SQL manual + actualizar `init.sql`.

> Nota de esta máquina: el puerto 5433 está ocupado por otro Postgres, por
> eso aquí la BD `el_constructor` vive en ese servidor con el rol dedicado
> `constructor` (ver `AGENTS.md` en la raíz del proyecto).

## Ejecución

```powershell
.\mvnw.cmd package -DskipTests
java -jar target\el-constructor-api-0.0.1-SNAPSHOT.jar
```

Variables de entorno útiles (tienen default de desarrollo):

| Variable                    | Default                                      |
| --------------------------- | -------------------------------------------- |
| `SPRING_DATASOURCE_URL`     | `jdbc:postgresql://localhost:5433/el_constructor` |
| `SPRING_DATASOURCE_USERNAME`| `postgres`                                   |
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
| POST   | /usuarios                 | —     | Registro (siempre CLIENTE si no indica)  |
| POST   | /usuarios/recuperar       | —     | Fija clave nueva con solo el documento   |
| PATCH  | /usuarios/password        | auth  | Cambio de clave propia                   |
| PUT    | /usuarios/perfil          | auth  | Edita nombre propio                      |
| POST   | /usuarios/foto            | auth  | Sube foto de perfil                      |
| GET    | /usuarios/me              | auth  | Perfil del token (valida sesión)         |
| GET    | /usuarios, /usuarios/{id} | ADMIN | Gestión de usuarios                      |
| PATCH  | /usuarios/{id}/rol        | ADMIN | `CLIENTE`/`ADMIN` (no autodegradarse)    |
| PATCH  | /usuarios/{id}/estado     | ADMIN | Borrado lógico (no autodesactivarse)     |
| GET    | /productos?q=&categoria=   | —     | Catálogo (solo activos)                  |
| GET    | /productos?inactivos=true | ADMIN | Catálogo completo                        |
| POST   | /productos                | ADMIN | Alta (201, valida precio/stock)          |
| PUT    | /productos/{id}           | ADMIN | Edición                                  |
| PATCH  | /productos/{id}/estado    | ADMIN | Descontinuar/restaurar                   |
| GET    | /pedidos?userId=          | propio| Historial (CLIENTE solo el suyo)         |
| POST   | /pedidos                  | auth  | Crea pedido (valida stock, total server) |
| GET    | /pedidos/todos            | ADMIN | Todos los pedidos                        |
| PATCH  | /pedidos/{id}/estado      | ADMIN | PENDIENTE→…→ENTREGADO/CANCELADO          |
| GET    | /reportes/resumen         | ADMIN | Cifras (sin CANCELADO en ventas)         |
| GET    | /reportes/top-productos   | ADMIN | Ranking por unidades + ingresos          |
| GET    | /reportes/ventas-por-dia  | ADMIN | Serie diaria con ceros                    |

Errores siempre JSON `{"message": "..."}`: 401 credenciales/token,
403 sin permiso, 404 inexistente, 409 duplicado, 400 validación/negocio.

La autorización por rol es manual en cada controlador (`AuthPrincipal` +
`AccesoDenegadoException`, ver `PedidoController`); `SecurityConfig` solo
separa rutas públicas de autenticadas.

## Pruebas

```powershell
.\mvnw.cmd test        # context-load contra BD real
.\test-smoke.ps1       # 26 checks end-to-end, limpia sus datos y restaura stock
```

## Seeds

`cliente@test.com / 123456` (CLIENTE), `admin@test.com / admin123` (ADMIN).
