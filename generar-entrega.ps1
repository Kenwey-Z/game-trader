# Genera la entrega de Game Trader en entrega\GameTrader-<versión>\ y su .zip: base de datos, API, app de gestión, app
# (APK e instalador de Windows), código fuente y documentación, con un LEEME.txt que dice en qué orden se monta todo.
# Antes comprueba que no hay cambios sin guardar y que pasan las pruebas; al final, que no se ha colado ningún secreto.
# Se lanza con generar-entrega.bat (doble clic). Opciones: -SinPruebas (para repetirla deprisa), -SinCatalogo.
param(
    [switch]$SinPruebas,
    [switch]$SinCatalogo,
    [string]$Mysql = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqldump.exe",
    [int]$Puerto = 3307,
    [string]$Usuario = "root"
)

$ErrorActionPreference = "Stop"
$raiz = $PSScriptRoot

function Paso($texto) { Write-Host ""; Write-Host "== $texto" -ForegroundColor Cyan }
function Fallo($texto) { Write-Host ""; Write-Host "ERROR: $texto" -ForegroundColor Red; exit 1 }

# Lanza un gradlew en una carpeta y para la entrega si falla
function Gradle($carpeta, [string[]]$tareas) {
    Push-Location (Join-Path $raiz $carpeta)
    try {
        & .\gradlew.bat @tareas --console=plain -q
        if ($LASTEXITCODE -ne 0) { Fallo "falló '$($tareas -join ' ')' en $carpeta" }
    } finally { Pop-Location }
}

# ---------- 1. Comprobaciones ----------

Paso "Comprobando el repositorio"
Push-Location $raiz
$cambios = git status --porcelain
Pop-Location
if ($cambios) { Fallo "hay cambios sin guardar en git. Haz commit (o descártalos) y vuelve a lanzar la entrega." }
$version = ([regex]::Match((Get-Content (Join-Path $raiz "api\build.gradle.kts") -Raw), 'version = "([^"]+)"')).Groups[1].Value
Write-Host "Versión $version"

if ($SinPruebas) {
    Write-Host "Sin pruebas (-SinPruebas)" -ForegroundColor Yellow
} else {
    Paso "Pruebas de la API";             Gradle "api" @("build")
    Paso "Pruebas de la app de gestión";  Gradle "admin" @("build")
    Paso "Pruebas de la app";             Gradle "app" @(":composeApp:escritorioTest")
}

# ---------- 2. Compilación ----------

Paso "Compilando la API";            Gradle "api" @("bootJar")
Paso "Compilando la app de gestión"; Gradle "admin" @("exe")
$firmado = Test-Path (Join-Path $raiz "app\keystore.properties")
if ($firmado) {
    Paso "Compilando el APK firmado";  Gradle "app" @(":androidApp:assembleRelease")
    $apk = Join-Path $raiz "app\androidApp\build\outputs\apk\release\androidApp-release.apk"
} else {
    Write-Host "No está app\keystore.properties: el APK irá sin firmar para publicar (versión de depuración)" -ForegroundColor Yellow
    Paso "Compilando el APK";          Gradle "app" @(":androidApp:assembleDebug")
    $apk = Join-Path $raiz "app\androidApp\build\outputs\apk\debug\androidApp-debug.apk"
}
Paso "Compilando el instalador de Windows"; Gradle "app" @(":composeApp:instaladorWindows")

# ---------- 3. Carpeta de la entrega ----------

Paso "Montando la carpeta de la entrega"
$entrega = Join-Path $raiz "entrega\GameTrader-$version"
if (Test-Path $entrega) { Remove-Item $entrega -Recurse -Force }
$carpetas = "1-base-de-datos", "2-api", "3-gestion", "4-app", "5-codigo", "6-documentacion"
$carpetas | ForEach-Object { New-Item -ItemType Directory -Path (Join-Path $entrega $_) | Out-Null }

# Base de datos: esquema, datos de la demo, migraciones y scripts de copia (nunca las copias en sí)
$bd = Join-Path $entrega "1-base-de-datos"
Get-ChildItem (Join-Path $raiz "database") -File | Where-Object { $_.Name -notlike "copia-*" } | Copy-Item -Destination $bd
Copy-Item (Join-Path $raiz "database\migraciones") $bd -Recurse
Copy-Item (Join-Path $raiz "database\fotos-demo") $bd -Recurse

# El catálogo (unos 25.000 juegos) sin las carátulas, que pesan unos 800 MB: se vuelven a descargar con el importador
$contrasenaBd = $null
if (-not $SinCatalogo) {
    if (Test-Path $Mysql) {
        $segura = Read-Host "Contraseña de $Usuario en MySQL para volcar el catálogo (vacío para no incluirlo)" -AsSecureString
        $contrasenaBd = [System.Net.NetworkCredential]::new("", $segura).Password
        if ($contrasenaBd) {
            $env:MYSQL_PWD = $contrasenaBd
            try {
                & $Mysql -u $Usuario -P $Puerto --default-character-set=utf8mb4 --no-create-info --skip-triggers `
                    --result-file=(Join-Path $bd "catalogo-sin-caratulas.sql") game_trader juego_catalogo
                if ($LASTEXITCODE -ne 0) { Fallo "no se pudo volcar el catálogo (¿MySQL arrancado y contraseña correcta?)" }
            } finally { $env:MYSQL_PWD = $null }
        }
    } else {
        Write-Host "No se encuentra mysqldump en ${Mysql}: la entrega va sin el volcado del catálogo" -ForegroundColor Yellow
    }
}

# API: el .jar y un ejemplo de cómo arrancarla, con las variables de entorno vacías
$api = Join-Path $entrega "2-api"
Copy-Item (Join-Path $raiz "api\build\libs\gametrader-api-$version.jar") $api
Copy-Item (Join-Path $raiz "api\README.md") $api
@"
@echo off
rem Ejemplo para arrancar la API. Copia este archivo como arrancar-api.bat y rellena los valores (nunca se entregan).
set DB_HOST=localhost
set DB_PORT=3307
set DB_USER=root
set DB_PASSWORD=
rem Una cadena larga y aleatoria (al menos 32 caracteres) para firmar las sesiones
set JWT_SECRET=
rem Correo para confirmar cuentas y cambiar el email (opcional)
set CORREO_USUARIO=
set CORREO_CONTRASENA=
java -jar gametrader-api-$version.jar
"@ | Set-Content (Join-Path $api "arrancar-api.ejemplo.bat") -Encoding ASCII

# App de gestión: el programa con su Java dentro y su configuración de ejemplo
$gestion = Join-Path $entrega "3-gestion"
Copy-Item (Join-Path $raiz "admin\build\exe\Game Trader Gestion") $gestion -Recurse
Copy-Item (Join-Path $raiz "admin\config.ejemplo.properties") (Join-Path $gestion "Game Trader Gestion\config.ejemplo.properties")
Copy-Item (Join-Path $raiz "admin\README.md") $gestion

# App: el APK de Android y el instalador de Windows
$app = Join-Path $entrega "4-app"
Copy-Item $apk (Join-Path $app "GameTrader-$version.apk")
Get-ChildItem (Join-Path $raiz "app\composeApp\build\instalador") -Filter *.exe | Copy-Item -Destination $app
Copy-Item (Join-Path $raiz "app\README.md") $app

# Código: solo lo que está en git (nada de lo ignorado: configuraciones, keystores, compilados)
Push-Location $raiz
git archive --format=zip --prefix="game_trader/" -o (Join-Path $entrega "5-codigo\game_trader-$version.zip") HEAD
Pop-Location

# Documentación: memoria, manuales, guías, diario, capturas y el CHANGELOG
$docs = Join-Path $entrega "6-documentacion"
Get-ChildItem (Join-Path $raiz "docs") -File | Copy-Item -Destination $docs
Copy-Item (Join-Path $raiz "docs\capturas") $docs -Recurse
Copy-Item (Join-Path $raiz "README.md"), (Join-Path $raiz "CHANGELOG.md") $docs

@"
GAME TRADER $version - ENTREGA
==============================

Compraventa de consolas, videojuegos y accesorios retro entre particulares.
Proyecto de fin de ciclo de DAM de Alejandro López Domínguez.

QUÉ HAY EN CADA CARPETA

1-base-de-datos   Esquema de MySQL, plataformas, datos de la demo, migraciones, scripts de copia y restauración
                  y, si se incluyó, el catálogo de juegos sin carátulas (catalogo-sin-caratulas.sql).
2-api             La API (un único .jar con todo dentro) y un ejemplo para arrancarla.
3-gestion         La app de gestión para Windows (no necesita Java instalado) y su configuración de ejemplo.
4-app             La app para Android (.apk) y su instalador para Windows (.exe).
5-codigo          El código fuente completo (lo que hay en el repositorio).
6-documentacion   Memoria, manuales, guía para mover el servidor, diario de desarrollo y capturas.

EN QUÉ ORDEN SE MONTA

1. MySQL 8 en el puerto 3307 (o cualquier otro, cambiándolo en la API y en la app de gestión).
2. Base de datos, desde 1-base-de-datos (ver su README.md):
     mysql -u root -p -P 3307 --default-character-set=utf8mb4 -e "source schema.sql"
     mysql -u root -p -P 3307 --default-character-set=utf8mb4 -e "source plataformas.sql"
     mysql -u root -p -P 3307 --default-character-set=utf8mb4 -e "source datos_prueba.sql"
   Catálogo, si se incluyó:
     mysql -u root -p -P 3307 --default-character-set=utf8mb4 game_trader -e "source catalogo-sin-caratulas.sql"
   Las carátulas se descargan con el importador del código (admin: gradlew importarCatalogo).
3. API: copiar 2-api\arrancar-api.ejemplo.bat como arrancar-api.bat, rellenar la contraseña de MySQL y
   JWT_SECRET, y lanzarlo. Necesita Java 17 o más nuevo. Escucha en el puerto 8080.
4. App de gestión: copiar config.ejemplo.properties como config.properties junto al .exe, rellenarlo y abrir
   "Game Trader Gestion.exe". Desde ella también se puede arrancar y parar la API.
5. App: instalar el .apk en Android o el .exe en Windows. En Ajustes (tocando 7 veces la versión) se puede
   cambiar la dirección del servidor si no es la de siempre.

Las contraseñas no se entregan nunca: cada archivo de configuración tiene su versión .ejemplo.
"@ | Set-Content (Join-Path $entrega "LEEME.txt") -Encoding UTF8

# ---------- 4. Que no haya secretos ----------

Paso "Buscando secretos en la entrega"
$prohibidos = Get-ChildItem $entrega -Recurse -File | Where-Object {
    $_.Name -in @("config.properties", "keystore.properties", "local.properties", ".env") -or $_.Extension -in @(".jks", ".keystore", ".p12")
}
# Los valores de las contraseñas que hay en este equipo (sin enseñarlos nunca): no pueden aparecer en ningún texto
$secretos = @()
$propiedades = @{ "app\keystore.properties" = "storePassword|keyPassword"; "admin\config.properties" = "db\.contrasena" }
foreach ($archivo in $propiedades.Keys) {
    $ruta = Join-Path $raiz $archivo
    if (Test-Path $ruta) {
        Get-Content $ruta | Where-Object { $_ -match "^($($propiedades[$archivo]))\s*=\s*(.+)$" } | ForEach-Object { $secretos += $Matches[2].Trim() }
    }
}
if ($contrasenaBd) { $secretos += $contrasenaBd }
# Una contraseña muy corta aparece por casualidad dentro de cualquier dato de prueba ("clave1234", "123456"), así que
# no se puede buscar: se avisa para cambiarla antes de publicar nada
if ($secretos | Where-Object { $_.Length -lt 8 }) {
    Write-Host "Aviso: alguna contraseña de este equipo tiene menos de 8 caracteres y no se puede comprobar. Conviene cambiarla." -ForegroundColor Yellow
}
$secretos = $secretos | Where-Object { $_.Length -ge 8 } | Select-Object -Unique
$conSecreto = Get-ChildItem $entrega -Recurse -File |
    Where-Object { $_.Extension -in @(".txt", ".md", ".sql", ".properties", ".bat", ".ps1", ".yml", ".json", ".xml", ".cfg") } |
    Where-Object { $texto = Get-Content $_.FullName -Raw; $secretos | Where-Object { $texto -and $texto.Contains($_) } }
Push-Location $raiz
$enGit = $secretos | Where-Object { git grep -q -F -e $_ HEAD; $LASTEXITCODE -eq 0 }
Pop-Location
$contrasenaBd = $null
if ($prohibidos -or $conSecreto -or $enGit) {
    $prohibidos + $conSecreto | ForEach-Object { Write-Host "  $($_.FullName.Substring($entrega.Length + 1))" -ForegroundColor Red }
    if ($enGit) { Write-Host "  Una contraseña de este equipo aparece en el código de git" -ForegroundColor Red }
    Remove-Item $entrega -Recurse -Force
    Fallo "la entrega llevaba algún secreto y se ha borrado. Revisa los archivos de arriba."
}
Write-Host "Sin secretos"

# ---------- 5. El .zip ----------

Paso "Comprimiendo"
$zip = "$entrega.zip"
if (Test-Path $zip) { Remove-Item $zip -Force }
Compress-Archive -Path $entrega -DestinationPath $zip -CompressionLevel Optimal
$megas = [math]::Round((Get-Item $zip).Length / 1MB, 1)
Write-Host ""
Write-Host "Entrega lista: $zip ($megas MB)" -ForegroundColor Green
