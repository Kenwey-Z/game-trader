# Game Trader · Restaura en este ordenador una copia hecha con exportar-datos.ps1: la base de datos y las fotos.
#
# ¡Cuidado! Borra la base de datos game_trader de este ordenador y la sustituye por la de la copia, y vacía la
# carpeta de fotos antes de copiar las de la copia. Por eso pide confirmación (o -SinPreguntar).
# La contraseña de MySQL se toma de la variable DB_PASSWORD o se pide al ejecutar el script.
# Uso:  powershell -ExecutionPolicy Bypass -File database\importar-datos.ps1 -Archivo copia-gametrader-AAAAMMDD-HHMM.zip

param(
    [Parameter(Mandatory = $true)][string]$Archivo,
    [string]$Mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
    [string]$Servidor = "127.0.0.1",
    [int]$Puerto = 3307,
    [string]$Usuario = "root",
    [string]$FotosDir = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot "..\api\uploads")),
    [switch]$SinPreguntar
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path $Archivo)) { Write-Error "No existe el archivo '$Archivo'." }
if (-not (Test-Path $Mysql)) { Write-Error "No se encuentra mysql.exe en '$Mysql'. Indica la ruta con -Mysql." }

if (-not $SinPreguntar) {
    Write-Host "Se va a BORRAR la base de datos game_trader de este ordenador y las fotos de $FotosDir,"
    Write-Host "y se van a sustituir por las de la copia."
    if ((Read-Host "Escribe SI para continuar") -ne "SI") { Write-Host "Cancelado."; return }
}

$contrasena = $env:DB_PASSWORD
if (-not $contrasena) {
    $segura = Read-Host "Contraseña de MySQL ($Usuario)" -AsSecureString
    $contrasena = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura))
}
$env:MYSQL_PWD = $contrasena

# Ejecuta SQL en MySQL siempre en utf8mb4: si no, las tildes y la ñ se guardan mal
function Invoke-Sql([string]$sql) {
    & $Mysql -h $Servidor -P $Puerto -u $Usuario --default-character-set=utf8mb4 -e $sql
    if ($LASTEXITCODE -ne 0) { throw "MySQL ha devuelto un error (código $LASTEXITCODE)." }
}

$temporal = Join-Path ([IO.Path]::GetTempPath()) ("importar-gametrader-" + [Guid]::NewGuid())

try {
    Write-Host "1/3 Descomprimiendo la copia..."
    Expand-Archive -Path $Archivo -DestinationPath $temporal
    $sql = Join-Path $temporal "game_trader.sql"
    if (-not (Test-Path $sql)) { throw "La copia no tiene game_trader.sql: no está hecha con exportar-datos.ps1." }

    Write-Host "2/3 Restaurando la base de datos..."
    # La copia trae el CREATE DATABASE y todas las tablas con sus datos
    Invoke-Sql "DROP DATABASE IF EXISTS game_trader"
    Push-Location $temporal
    try {
        Invoke-Sql "source game_trader.sql"
    } finally {
        Pop-Location
    }

    Write-Host "3/3 Copiando las fotos a $FotosDir..."
    New-Item -ItemType Directory -Force $FotosDir | Out-Null
    Get-ChildItem $FotosDir -File | Remove-Item -Force
    $fotos = Join-Path $temporal "fotos"
    if (Test-Path $fotos) { Get-ChildItem $fotos -File | Copy-Item -Destination $FotosDir }

    Write-Host "Copia restaurada: $((Get-ChildItem $FotosDir -File).Count) fotos."
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    Remove-Item $temporal -Recurse -Force -ErrorAction SilentlyContinue
}
