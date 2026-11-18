# Game Trader · Deja la base de datos y las fotos en el estado inicial de la demo, en un solo paso.
#
# 1. Crea la base de datos de cero con schema.sql, plataformas.sql y datos_prueba.sql. Si el catálogo de juegos ya estaba
#    importado, lo guarda antes y lo vuelve a cargar después, y enlaza con él los juegos de la demo
# 2. Vacía la carpeta de fotos de la API y copia en ella las fotos de fotos-demo/.
# 3. Enlaza cada foto con su anuncio u objeto de biblioteca según el nombre del archivo:
#      anuncio-<id>-<posición>.jpg   -> foto número <posición> (1 a 5) del anuncio <id>
#      biblioteca-<id>.jpg           -> foto del objeto de biblioteca <id>
#    También valen .jpeg, .png y .webp. Los archivos con otro nombre se ignoran.
#
# La contraseña de MySQL se toma de la variable DB_PASSWORD o se pide al ejecutar el script.
# Uso, desde cualquier carpeta:  powershell -ExecutionPolicy Bypass -File database\restaurar-demo.ps1

param(
    [string]$Mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe",
    [string]$Servidor = "127.0.0.1",
    [int]$Puerto = 3307,
    [string]$Usuario = "root",
    [string]$FotosDir = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot "..\api\uploads"))
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path $Mysql)) {
    Write-Error "No se encuentra mysql.exe en '$Mysql'. Indica la ruta con -Mysql."
}

# La contraseña va en MYSQL_PWD para que no se vea en la línea de comandos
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

try {
    # El catálogo de juegos no está en los datos de prueba: lo rellena el importador de la app de gestión y tarda
    # horas. Si ya está importado, se guarda antes de borrar la base de datos y se vuelve a cargar después
    $mysqldump = Join-Path (Split-Path $Mysql) "mysqldump.exe"
    $copiaCatalogo = Join-Path ([IO.Path]::GetTempPath()) "gametrader-catalogo.sql"
    $hayCatalogo = $false
    $juegos = & $Mysql -h $Servidor -P $Puerto -u $Usuario -N -B -e "SELECT COUNT(*) FROM game_trader.juego_catalogo" 2>$null
    if ($LASTEXITCODE -eq 0 -and [int]$juegos -gt 0) {
        Write-Host "0/3 Guardando el catálogo de juegos ($juegos juegos) para no tener que importarlo otra vez..."
        & $mysqldump -h $Servidor -P $Puerto -u $Usuario --default-character-set=utf8mb4 --no-create-info --hex-blob `
            --result-file=$copiaCatalogo game_trader juego_catalogo caratula_juego
        if ($LASTEXITCODE -ne 0) { throw "No se ha podido guardar el catálogo (código $LASTEXITCODE)." }
        $hayCatalogo = $true
    }

    Write-Host "1/3 Creando la base de datos con los datos de prueba..."
    Push-Location $PSScriptRoot
    # Una llamada por archivo: mysql no admite dos "source" seguidos en el mismo -e
    try {
        Invoke-Sql "source schema.sql"
        Invoke-Sql "source plataformas.sql"
        Invoke-Sql "source datos_prueba.sql"
        if ($hayCatalogo) {
            Invoke-Sql "USE game_trader; source $($copiaCatalogo -replace '\\', '/')"
            Invoke-Sql "source enlazar-catalogo-demo.sql"
            Remove-Item $copiaCatalogo -Force
        }
    } finally {
        Pop-Location
    }

    Write-Host "2/3 Copiando las fotos de la demo a $FotosDir..."
    New-Item -ItemType Directory -Force $FotosDir | Out-Null
    Get-ChildItem $FotosDir -File | Remove-Item -Force

    $origen = Join-Path $PSScriptRoot "fotos-demo"
    $sentencias = New-Object System.Collections.Generic.List[string]
    if (Test-Path $origen) {
        foreach ($archivo in Get-ChildItem $origen -File) {
            $nombre = $archivo.Name.ToLower()
            if ($nombre -match '^anuncio-(\d+)-([1-5])\.(jpg|jpeg|png|webp)$') {
                $sentencias.Add("INSERT INTO foto (anuncio_id, archivo, posicion) VALUES ($($Matches[1]), '$nombre', $($Matches[2]));")
            } elseif ($nombre -match '^biblioteca-(\d+)\.(jpg|jpeg|png|webp)$') {
                $sentencias.Add("UPDATE elemento_biblioteca SET foto = '$nombre' WHERE id = $($Matches[1]);")
            } else {
                continue
            }
            Copy-Item $archivo.FullName (Join-Path $FotosDir $nombre)
        }
    }

    Write-Host "3/3 Enlazando $($sentencias.Count) fotos con sus anuncios y objetos..."
    if ($sentencias.Count -gt 0) { Invoke-Sql ("USE game_trader; " + ($sentencias -join " ")) }

    Write-Host "Demo restaurada."
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
