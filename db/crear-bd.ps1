# Crea el rol y la base de datos en el PostgreSQL local (una sola vez).
#
# Uso normal:      .\db\crear-bd.ps1
# Otro puerto:     .\db\crear-bd.ps1 -PgPort 5433
#
# NO crea tablas: de eso se encarga Flyway cuando arranca la API
# (src/main/resources/db/migration). Es idempotente: si el rol o la
# base ya existen, no falla ni duplica nada.

param(
    [string]$PgHost = "localhost",
    [int]$PgPort = 5432,
    [string]$SuperUser = "postgres",
    [string]$AppUser = "constructor",
    [string]$AppPassword = "postgres123",
    [string]$Database = "el_constructor"
)

$ErrorActionPreference = "Stop"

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
    throw "No encontre psql.exe. Instala PostgreSQL o agrega su carpeta bin al PATH."
}

$psql = Find-Psql
Write-Output "psql: $psql"

# Conexion como superusuario: usa pgpass/PGPASSWORD y, si falla, pregunta.
& $psql -h $PgHost -p $PgPort -U $SuperUser -d postgres -w -tAc "SELECT 1" 2>$null | Out-Null
if ($LASTEXITCODE -ne 0) {
    $secure = Read-Host "Clave del usuario '$SuperUser'" -AsSecureString
    $bstr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try {
        $env:PGPASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($bstr)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($bstr)
    }
    & $psql -h $PgHost -p $PgPort -U $SuperUser -d postgres -w -tAc "SELECT 1" 2>$null | Out-Null
    if ($LASTEXITCODE -ne 0) {
        throw "No pude conectarme como '$SuperUser'. Verifica la clave."
    }
}

# Rol de la aplicacion
$rolExiste = (& $psql -h $PgHost -p $PgPort -U $SuperUser -d postgres -w -tAc "SELECT 1 FROM pg_roles WHERE rolname = '$AppUser'").Trim()
if ($rolExiste -ne "1") {
    & $psql -h $PgHost -p $PgPort -U $SuperUser -d postgres -w -v ON_ERROR_STOP=1 `
        -c "CREATE ROLE $AppUser LOGIN PASSWORD '$AppPassword'" | Out-Null
    Write-Output "Rol '$AppUser' creado."
} else {
    Write-Output "Rol '$AppUser' ya existia."
}

# Base de datos
$bdExiste = (& $psql -h $PgHost -p $PgPort -U $SuperUser -d postgres -w -tAc "SELECT 1 FROM pg_database WHERE datname = '$Database'").Trim()
if ($bdExiste -ne "1") {
    & $psql -h $PgHost -p $PgPort -U $SuperUser -d postgres -w -v ON_ERROR_STOP=1 `
        -c "CREATE DATABASE $Database OWNER $AppUser" | Out-Null
    Write-Output "Base '$Database' creada (dueno: $AppUser)."
} else {
    Write-Output "Base '$Database' ya existia."
}

# Prueba real por TCP con el usuario de la app (no usa la clave del superusuario).
$env:PGPASSWORD = $AppPassword
$check = (& $psql -h $PgHost -p $PgPort -U $AppUser -d $Database -w -tAc "SELECT current_user || ' @ ' || current_database()").Trim()
if ($LASTEXITCODE -ne 0) {
    throw "El rol '$AppUser' no puede entrar a '$Database'."
}
Write-Output "Conexion OK: $check"
Write-Output ""
Write-Output "Listo. Arranca la API: Flyway crea las tablas y DataLoader los seeds."
