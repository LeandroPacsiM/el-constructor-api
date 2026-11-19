# Smoke test de la API El Constructor (Fase 7).
# Uso: .\test-smoke.ps1 [-BaseUrl http://127.0.0.1:8080/api]
# Requiere la API corriendo y la BD con seeds. Crea datos de prueba
# (producto + pedido) y los limpia al final con psql (no Docker).
# No usa tildes a proposito para que se lea bien en cualquier consola
# de Windows.

param(
    [string]$BaseUrl = "http://127.0.0.1:8080/api",
    [string]$PgHost = "localhost",
    [int]$PgPort = 5432,
    [string]$PgUser = "constructor",
    [string]$PgPassword = "postgres123",
    [string]$PgDatabase = "el_constructor"
)

$ErrorActionPreference = "Stop"
$pass = 0
$fail = 0
$failed = @()

function Check([string]$name, [scriptblock]$body) {
  try {
    & $body
    $script:pass++
    Write-Output "  OK   $name"
  } catch {
    $script:fail++
    $script:failed += $name
    Write-Output "  FALLA $name -> $($_.Exception.Message)"
  }
}

function Assert($cond, [string]$msg) {
  if (-not $cond) { throw $msg }
}

function Find-Psql {
  $cmd = Get-Command psql -ErrorAction SilentlyContinue
  if ($cmd) { return $cmd.Source }
  foreach ($root in @("C:\Program Files\PostgreSQL", "C:\Program Files (x86)\PostgreSQL")) {
    if (-not (Test-Path $root)) { continue }
    foreach ($dir in (Get-ChildItem $root -Directory | Sort-Object Name -Descending)) {
      $exe = Join-Path $dir.FullName "bin\psql.exe"
      if (Test-Path $exe) { return $exe }
    }
  }
  return $null
}

$psql = Find-Psql

# Ejecuta SQL directo contra la BD local (limpieza del smoke test).
function PsqlExec([string]$sql) {
  if (-not $psql) { throw "psql.exe no encontrado: instala PostgreSQL o agrega su bin al PATH" }
  $previo = $env:PGPASSWORD
  $env:PGPASSWORD = $PgPassword
  try {
    & $psql -h $PgHost -p $PgPort -U $PgUser -d $PgDatabase -w -v ON_ERROR_STOP=1 -c $sql | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "psql fallo con codigo $LASTEXITCODE" }
  } finally {
    if ($null -eq $previo) { Remove-Item Env:\PGPASSWORD -ErrorAction SilentlyContinue }
    else { $env:PGPASSWORD = $previo }
  }
}

function Api([string]$method, [string]$path, $token, $body) {
  $headers = @{}
  if ($token) { $headers.Authorization = "Bearer $token" }
  $params = @{
    Uri         = "$BaseUrl$path"
    Method      = $method
    Headers     = $headers
    ContentType = "application/json"
    TimeoutSec  = 15
  }
  if ($body -ne $null) { $params.Body = ($body | ConvertTo-Json -Depth 5) }
  $result = Invoke-RestMethod @params
  # Emision elemento por elemento: evita que un arreglo llegue como un
  # solo objeto por la tuberia y rompa los Where-Object posteriores.
  if ($result -is [array]) { foreach ($item in $result) { $item } }
  else { $result }
}

function ApiStatus([string]$method, [string]$path, $token, $body) {
  try {
    Api $method $path $token $body | Out-Null
    return -1  # no debio responder 2xx
  } catch {
    $resp = $_.Exception.Response
    if ($resp -and $resp.StatusCode) { return [int]$resp.StatusCode.value__ }
    throw "sin respuesta HTTP: $($_.Exception.Message)"
  }
}

Write-Output "== El Constructor API smoke test =="
Write-Output "Base: $BaseUrl"

# --- Auth ---
$tokC = $null; $tokA = $null; $tokS = $null
Check "login cliente" {
  $r = Api POST "/usuarios/login" $null @{ documento = "cliente@test.com"; clave = "123456" }
  Assert ($r.token -and $r.user.rol -eq "CLIENTE") "token o rol invalido"
  $script:tokC = $r.token
}
Check "login admin" {
  $r = Api POST "/usuarios/login" $null @{ documento = "admin@test.com"; clave = "admin123" }
  Assert ($r.user.rol -eq "ADMIN") "rol invalido"
  $script:tokA = $r.token
}
Check "login staff" {
  $r = Api POST "/usuarios/login" $null @{ documento = "staff@test.com"; clave = "123456" }
  Assert ($r.user.rol -eq "STAFF") "rol invalido"
  $script:tokS = $r.token
}
Check "login clave mala -> 401" {
  Assert ((ApiStatus POST "/usuarios/login" $null @{ documento = "cliente@test.com"; clave = "xxx" }) -eq 401) "no fue 401"
}
Check "me con token -> 200" {
  $r = Api GET "/usuarios/me" $tokC
  Assert ($r.documento -eq "cliente@test.com" -and $r.activo -eq $true) "perfil invalido"
}
Check "me con token malo -> 401" {
  Assert ((ApiStatus GET "/usuarios/me" "MALO" $null) -eq 401) "no fue 401"
}

# --- Usuarios admin ---
Check "lista usuarios admin -> 200 con activo" {
  $r = Api GET "/usuarios" $tokA
  Assert ($r.Count -ge 2 -and $r[0].activo -ne $null) "lista invalida"
}
Check "lista usuarios cliente -> 403" {
  Assert ((ApiStatus GET "/usuarios" $tokC $null) -eq 403) "no fue 403"
}
Check "staff no gestiona usuarios -> 403" {
  Assert ((ApiStatus GET "/usuarios" $tokS $null) -eq 403) "no fue 403"
}
Check "usuario 99 -> 404" {
  Assert ((ApiStatus GET "/usuarios/99" $tokA $null) -eq 404) "no fue 404"
}

# --- Productos ---
$prodId = $null
$p0 = Api GET "/productos" $null | Where-Object { $_.id -eq 1 } | Select-Object -First 1
$stockOrig = [int]$p0.stock
Check "catalogo publico trae activos" {
  $r = Api GET "/productos" $null
  Assert (($r | Where-Object { $_.activo -eq $false }).Count -eq 0) "hay inactivos"
}
Check "crear producto admin -> 201" {
  $r = Api POST "/productos" $tokA @{ nombre = "Producto Smoke Test"; precio = 9.9; stock = 10; categoria = "Herramientas"; imagen = $null }
  Assert ($r.id -gt 0 -and $r.activo -eq $true) "creacion invalida"
  $script:prodId = $r.id
}
Check "crear producto cliente -> 403" {
  Assert ((ApiStatus POST "/productos" $tokC @{ nombre = "X"; precio = 1; stock = 1; categoria = "Y" }) -eq 403) "no fue 403"
}
Check "crear producto staff -> 403" {
  Assert ((ApiStatus POST "/productos" $tokS @{ nombre = "X"; precio = 1; stock = 1; categoria = "Y" }) -eq 403) "no fue 403"
}
Check "crear producto precio negativo -> 400" {
  Assert ((ApiStatus POST "/productos" $tokA @{ nombre = "Malo"; precio = -5; stock = 1; categoria = "X" }) -eq 400) "no fue 400"
}
Check "editar producto -> 200" {
  $r = Api PUT "/productos/$prodId" $tokA @{ nombre = "Producto Smoke Test"; precio = 11.5; stock = 10; categoria = "Herramientas"; imagen = $null }
  Assert ($r.precio -eq 11.5) "precio no cambio"
}
Check "descontinuar oculta del catalogo" {
  Api PATCH "/productos/$prodId/estado" $tokA @{ activo = $false } | Out-Null
  $r = Api GET "/productos" $null
  Assert (-not ($r.id -contains $prodId)) "sigue visible"
  $t = Api GET "/productos?inactivos=true" $tokA
  Assert ((($t | Where-Object { $_.id -eq $prodId }).activo) -eq $false) "admin no lo ve inactivo"
}
Check "restaurar devuelve al catalogo" {
  Api PATCH "/productos/$prodId/estado" $tokA @{ activo = $true } | Out-Null
  $r = Api GET "/productos" $null
  Assert ($r.id -contains $prodId) "no volvio"
}

# --- Pedidos ---
$pedidoId = $null
Check "crear pedido descuenta stock" {
  $r = Api POST "/pedidos" $tokC @{ userId = 1; items = @(@{ productoId = 1; cantidad = 2 }) }
  Assert ($r.estado -eq "PENDIENTE") "estado invalido"
  $script:pedidoId = $r.id
  $p1 = Api GET "/productos" $null | Where-Object { $_.id -eq 1 } | Select-Object -First 1
  Assert ([int]$p1.stock -eq ($stockOrig - 2)) "stock no bajo"
}
Check "pedido sin stock -> 400" {
  Assert ((ApiStatus POST "/pedidos" $tokC @{ userId = 1; items = @(@{ productoId = 1; cantidad = 99999 }) }) -eq 400) "no fue 400"
}
Check "cliente ve su pedido, admin ve todos" {
  $m = Api GET "/pedidos?userId=1" $tokC
  Assert ($m.id -contains $pedidoId) "cliente no lo ve"
  $t = Api GET "/pedidos/todos" $tokA
  Assert ($t.id -contains $pedidoId) "admin no lo ve"
}
Check "todos como cliente -> 403" {
  Assert ((ApiStatus GET "/pedidos/todos" $tokC $null) -eq 403) "no fue 403"
}
Check "admin avanza estado -> 200" {
  $r = Api PATCH "/pedidos/$pedidoId/estado" $tokA @{ estado = "CONFIRMADO" }
  Assert ($r.estado -eq "CONFIRMADO") "no cambio"
}
Check "estado invalido -> 400" {
  Assert ((ApiStatus PATCH "/pedidos/$pedidoId/estado" $tokA @{ estado = "MAL" }) -eq 400) "no fue 400"
}
Check "cliente cambia estado -> 403" {
  Assert ((ApiStatus PATCH "/pedidos/$pedidoId/estado" $tokC @{ estado = "ENVIADO" }) -eq 403) "no fue 403"
}

# --- STAFF: caja y recojo ---
$ventaId = $null
$codigoRecojo = $null
$publicoId = $null
Check "staff ve pedidos online con codigo" {
  $r = Api GET "/pedidos/online" $tokS
  $p = $r | Where-Object { $_.id -eq $pedidoId } | Select-Object -First 1
  Assert ($p -and $p.canal -eq "ONLINE") "no aparece el pedido online"
  Assert ($p.codigoRecojo -and $p.codigoRecojo.Length -eq 6) "codigo invalido"
  $script:codigoRecojo = $p.codigoRecojo
}
Check "staff avanza online a listo" {
  $r1 = Api PATCH "/pedidos/$pedidoId/estado" $tokS @{ estado = "EN_PREPARACION" }
  Assert ($r1.estado -eq "EN_PREPARACION") "no paso a preparacion"
  $r2 = Api PATCH "/pedidos/$pedidoId/estado" $tokS @{ estado = "LISTO_PARA_RECOGER" }
  Assert ($r2.estado -eq "LISTO_PARA_RECOGER") "no paso a listo"
}
Check "staff no entrega sin codigo -> 403" {
  Assert ((ApiStatus PATCH "/pedidos/$pedidoId/estado" $tokS @{ estado = "ENTREGADO" }) -eq 403) "no fue 403"
}
Check "staff no ve todos los pedidos -> 403" {
  Assert ((ApiStatus GET "/pedidos/todos" $tokS $null) -eq 403) "no fue 403"
}
Check "codigo incorrecto -> 404" {
  Assert ((ApiStatus GET "/pedidos/recojo/ZZZZZZ" $tokS $null) -eq 404) "GET no fue 404"
  Assert ((ApiStatus POST "/pedidos/recojo/entregar" $tokS @{ codigo = "ZZZZZZ" }) -eq 404) "POST no fue 404"
}
Check "staff entrega con codigo -> 200" {
  $v = Api GET "/pedidos/recojo/$codigoRecojo" $tokS
  Assert ($v.id -eq $pedidoId) "codigo no trae el pedido"
  $e = Api POST "/pedidos/recojo/entregar" $tokS @{ codigo = $codigoRecojo }
  Assert ($e.estado -eq "ENTREGADO") "no quedo entregado"
}
Check "codigo usado -> 400" {
  Assert ((ApiStatus POST "/pedidos/recojo/entregar" $tokS @{ codigo = $codigoRecojo }) -eq 400) "no fue 400"
}
Check "cliente no vende en tienda -> 403" {
  Assert ((ApiStatus POST "/pedidos/tienda" $tokC @{ items = @(@{ productoId = 1; cantidad = 1 }) }) -eq 403) "no fue 403"
}
Check "staff crea venta de tienda" {
  $r = Api POST "/pedidos/tienda" $tokS @{ clienteNombre = "Cliente Mostrador"; items = @(@{ productoId = 1; cantidad = 1 }) }
  Assert ($r.canal -eq "TIENDA" -and $r.estado -eq "ENTREGADO") "venta invalida"
  Assert ($r.vendedor -eq "Vendedor Mostrador" -and $r.userId -eq $null) "vendedor/cliente invalido"
  Assert ($r.codigoRecojo -eq $null) "venta de tienda con codigo"
  $script:ventaId = $r.id
  $p1 = Api GET "/productos" $null | Where-Object { $_.id -eq 1 } | Select-Object -First 1
  Assert ([int]$p1.stock -eq ($stockOrig - 3)) "stock no bajo"
}
Check "registro publico no crea ADMIN" {
  try { PsqlExec "DELETE FROM usuarios WHERE documento = 'smoke-publico@test.com';" } catch {}
  $r = Api POST "/usuarios" $null @{ nombre = "Smoke Publico"; documento = "smoke-publico@test.com"; clave = "123456"; rol = "ADMIN" }
  Assert ($r.rol -eq "CLIENTE") "se creo como $($r.rol)"
  $script:publicoId = $r.id
}
Check "admin asigna STAFF" {
  $r = Api PATCH "/usuarios/$publicoId/rol" $tokA @{ rol = "STAFF" }
  Assert ($r.rol -eq "STAFF") "no cambio a STAFF"
}

# --- Reportes ---
Check "resumen admin -> 200" {
  $r = Api GET "/reportes/resumen" $tokA
  Assert ($r.usuariosTotal -ge 2 -and $r.ventasTotal -gt 0) "resumen invalido"
}
Check "top + dias admin -> 200" {
  $t = Api GET "/reportes/top-productos?limite=3" $tokA
  $v = Api GET "/reportes/ventas-por-dia?dias=3" $tokA
  Assert ($t.Count -ge 1 -and $v.Count -eq 3) "reportes invalidos"
}
Check "reportes cliente -> 403" {
  Assert ((ApiStatus GET "/reportes/resumen" $tokC $null) -eq 403) "no fue 403"
}
Check "reportes staff -> 403" {
  Assert ((ApiStatus GET "/reportes/resumen" $tokS $null) -eq 403) "no fue 403"
}
Check "ventas todas admin -> 200" {
  $r = Api GET "/reportes/ventas" $tokA
  Assert ($r.cantidad -ge 2 -and $r.total -gt 0 -and $r.pedidos.Count -eq $r.cantidad) "ventas invalidas"
}
Check "ventas filtra canal y vendedor" {
  $me = Api GET "/usuarios/me" $tokS
  $tv = Api GET "/reportes/ventas?vendedorId=$($me.id)" $tokA
  Assert ($tv.cantidad -ge 1 -and $tv.total -gt 0) "filtro vendedor malo"
  $on = Api GET "/reportes/ventas?canal=ONLINE" $tokA
  Assert ($on.cantidad -ge 1) "filtro online malo"
  Assert ((ApiStatus GET "/reportes/ventas?canal=MOSTRADOR" $tokA $null) -eq 400) "canal malo no fue 400"
}
Check "ventas staff -> 403" {
  Assert ((ApiStatus GET "/reportes/ventas" $tokS $null) -eq 403) "no fue 403"
}
Check "staff lista tienda -> 200" {
  $t = Api GET "/pedidos/tienda" $tokS
  Assert ($t.Count -ge 1 -and ($t | Where-Object { $_.canal -ne "TIENDA" }).Count -eq 0) "tienda invalida"
}
Check "tienda cliente -> 403" {
  Assert ((ApiStatus GET "/pedidos/tienda" $tokC $null) -eq 403) "no fue 403"
}

# --- Limpieza: borrar pedido y producto de prueba, restaurar stock ---
Check "limpieza" {
  $ids = @(@($pedidoId, $ventaId) | Where-Object { $null -ne $_ })
  if ($ids.Count -gt 0) {
    try {
      PsqlExec ("DELETE FROM pedidos WHERE id IN (" + ($ids -join ",") + ");")
    } catch {
      throw "no se pudo borrar los pedidos: $($_.Exception.Message)"
    }
  }
  try {
    PsqlExec "DELETE FROM usuarios WHERE documento = 'smoke-publico@test.com';"
  } catch {
    throw "no se pudo borrar el usuario publico: $($_.Exception.Message)"
  }
  try {
    PsqlExec "DELETE FROM productos WHERE id = $prodId;"
  } catch {
    Api PATCH "/productos/$prodId/estado" $tokA @{ activo = $false } | Out-Null
  }
  try {
    Api PUT "/productos/1" $tokA @{ nombre = "Cemento Andino 42.5kg"; precio = 28.5; stock = $stockOrig; categoria = "Cemento"; imagen = "http://192.168.18.228:8080/api/img/cemento-andino.jpg" } | Out-Null
  } catch {
    throw "no se pudo restaurar stock: $($_.Exception.Message)"
  }
  $p1 = Api GET "/productos" $null | Where-Object { $_.id -eq 1 } | Select-Object -First 1
  Assert ([int]$p1.stock -eq $stockOrig) "stock no restaurado"
}

Write-Output ""
Write-Output "== Resultado: $pass OK, $fail FALLAS =="
if ($fail -gt 0) { Write-Output ($failed -join "`n"); exit 1 }
