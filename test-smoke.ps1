# Smoke test de la API El Constructor (Fase 7).
# Uso: .\test-smoke.ps1 [-BaseUrl http://127.0.0.1:8080/api]
# Requiere la API corriendo y la BD con seeds. Crea datos de prueba
# (producto + pedido) y los limpia al final. No usa tildes a proposito
# para que se lea bien en cualquier consola de Windows.

param([string]$BaseUrl = "http://127.0.0.1:8080/api")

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
$tokC = $null; $tokA = $null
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

# --- Limpieza: borrar pedido y producto de prueba, restaurar stock ---
Check "limpieza" {
  try {
    docker exec bd_v2_postgres psql -U postgres -d el_constructor -c "DELETE FROM pedidos WHERE id = $pedidoId;" | Out-Null
  } catch {
    throw "no se pudo borrar el pedido: $($_.Exception.Message)"
  }
  try {
    docker exec bd_v2_postgres psql -U postgres -d el_constructor -c "DELETE FROM productos WHERE id = $prodId;" | Out-Null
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
