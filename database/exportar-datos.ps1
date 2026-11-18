# Game Trader · Guarda en un solo .zip todos los datos del servidor, para llevarlos a otro ordenador o como
# copia de seguridad: la base de datos entera (usuarios, anuncios, reseñas, mensajes...) y las fotos subidas.
#
# El .zip se restaura en el otro ordenador con importar-datos.ps1. Las copias no se borran solas: cada una lleva la fecha y
# la hora en el nombre, y las antiguas hay que borrarlas a mano
# La contraseña de MySQL se toma de la variable DB_PASSWORD o se pide al ejecutar el script.
# Uso, desde cualquier carpeta:  powershell -ExecutionPolicy Bypass -File database\exportar-datos.ps1

param(
    [string]$Mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
    [string]$Servidor = "127.0.0.1",
    [int]$Puerto = 3307,
    [string]$Usuario = "root",
    [string]$FotosDir = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot "..\api\uploads")),
    # Las copias van a D:\GameTrader\Copias, fuera del proyecto y de la carpeta del sistema. En un ordenador sin disco D:,
    # a la carpeta desde la que se lanza el script. Se puede elegir otra con -Destino
    [string]$Destino = $(if (Test-Path "D:\") { "D:\GameTrader\Copias" } else { (Get-Location).Path })
)

$ErrorActionPreference = "Stop"

# mysqldump está en la misma carpeta que mysql.exe
$mysqldump = Join-Path (Split-Path $Mysql) "mysqldump.exe"
if (-not (Test-Path $mysqldump)) {
    Write-Error "No se encuentra mysqldump.exe en '$mysqldump'. Indica la ruta de mysql.exe con -Mysql."
}

# La contraseña va en MYSQL_PWD para que no se vea en la línea de comandos
$contrasena = $env:DB_PASSWORD
if (-not $contrasena) {
    $segura = Read-Host "Contraseña de MySQL ($Usuario)" -AsSecureString
    $contrasena = [Runtime.InteropServices.Marshal]::PtrToStringAuto([Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura))
}
$env:MYSQL_PWD = $contrasena

$nombre = "copia-gametrader-" + (Get-Date -Format "yyyyMMdd-HHmm")
$temporal = Join-Path ([IO.Path]::GetTempPath()) $nombre
New-Item -ItemType Directory -Force $Destino | Out-Null
$zip = Join-Path $Destino "$nombre.zip"

try {
    New-Item -ItemType Directory -Force $temporal | Out-Null

    Write-Host "1/3 Copiando la base de datos..."
    # --result-file escribe el archivo tal cual, en utf8mb4. Con ">" PowerShell lo pasaría a UTF-16 y estropearía las tildes
    # --single-transaction: la copia es coherente aunque la API esté funcionando a la vez
    $archivoSql = Join-Path $temporal "game_trader.sql"
    & $mysqldump -h $Servidor -P $Puerto -u $Usuario --default-character-set=utf8mb4 --single-transaction `
        --databases game_trader "--result-file=$archivoSql"
    if ($LASTEXITCODE -ne 0) { throw "mysqldump ha devuelto un error (código $LASTEXITCODE)." }

    Write-Host "2/3 Copiando las fotos de $FotosDir..."
    $fotos = New-Item -ItemType Directory -Force (Join-Path $temporal "fotos")
    if (Test-Path $FotosDir) {
        Get-ChildItem $FotosDir -File | Copy-Item -Destination $fotos.FullName
    }
    $cantidad = (Get-ChildItem $fotos.FullName -File).Count

    Write-Host "3/3 Comprimiendo en $zip..."
    Compress-Archive -Path (Join-Path $temporal "*") -DestinationPath $zip -Force

    Write-Host "Copia guardada: $zip ($cantidad fotos)."
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
    Remove-Item $temporal -Recurse -Force -ErrorAction SilentlyContinue
}
