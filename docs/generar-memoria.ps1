# Genera docs/memoria.docx a partir de docs/memoria-plantilla.md sobre la plantilla del centro
# (docs/plantilla/Plantilla_Proyecto_DDAM_2025.docx): rellena la portada y el control de versiones, y sustituye los
# apartados de ejemplo por los de la memoria, con los estilos de títulos de la plantilla. El índice se actualiza al abrir
# el documento en Word. Uso: powershell -ExecutionPolicy Bypass -File docs\generar-memoria.ps1
$ErrorActionPreference = "Stop"
Add-Type -AssemblyName System.IO.Compression.FileSystem, System.Drawing

$docs = $PSScriptRoot
$plantilla = Join-Path $docs "plantilla\Plantilla_Proyecto_DDAM_2025.docx"
$markdown = Join-Path $docs "memoria-plantilla.md"
$salida = Join-Path $docs "memoria.docx"
$trabajo = Join-Path ([IO.Path]::GetTempPath()) "memoria-docx"

$alumno = "Alejandro López Domínguez"
$titulo = "Game Trader: compraventa y colección de videojuegos retro"
$fecha = "29/11/26"
$ANCHO_TEXTO = 9921            # ancho útil de la página A4 de la plantilla, en twips
$EMU_POR_CM = 360000

if (Test-Path $trabajo) { Remove-Item $trabajo -Recurse -Force }
[IO.Compression.ZipFile]::ExtractToDirectory($plantilla, $trabajo)
$utf8 = New-Object System.Text.UTF8Encoding $false
$documento = [IO.File]::ReadAllText((Join-Path $trabajo "word\document.xml"))

function Escapar([string]$t) { $t.Replace("&", "&amp;").Replace("<", "&lt;").Replace(">", "&gt;").Replace('"', "&quot;") }

# Un trozo de texto con **negrita** y `código` convertido en runs de Word
function Runs([string]$texto, [string]$propiedades = "") {
    $partes = [regex]::Split($texto, '(\*\*[^*]+\*\*|`[^`]+`)')
    ($partes | Where-Object { $_ -ne "" } | ForEach-Object {
        if ($_ -match '^\*\*(.+)\*\*$') { "<w:r><w:rPr><w:b/>$propiedades</w:rPr><w:t xml:space=`"preserve`">$(Escapar $Matches[1])</w:t></w:r>" }
        elseif ($_ -match '^`(.+)`$') { "<w:r><w:rPr><w:rFonts w:ascii=`"Consolas`" w:hAnsi=`"Consolas`"/>$propiedades</w:rPr><w:t xml:space=`"preserve`">$(Escapar $Matches[1])</w:t></w:r>" }
        else { "<w:r><w:rPr>$propiedades</w:rPr><w:t xml:space=`"preserve`">$(Escapar $_)</w:t></w:r>" }
    }) -join ""
}

function Parrafo([string]$texto, [string]$pPr = "") { "<w:p><w:pPr>$pPr</w:pPr>$(Runs $texto)</w:p>" }

# ---------- Portada y control de versiones ----------

$documento = $documento.Replace("&lt;Nombre del Alumno&gt;.", (Escapar $alumno)).Replace("&lt;Nombre del Alumno&gt;", (Escapar $alumno))
$documento = $documento.Replace("&lt;Título del proyecto&gt;", (Escapar $titulo))
$documento = $documento -replace '&lt;fecha en formato[^&]*&gt;', $fecha

$versiones = @()
$lineas = [IO.File]::ReadAllLines($markdown, [Text.Encoding]::UTF8)
$enVersiones = $false
foreach ($l in $lineas) {
    if ($l -match '^\*\*Control de versiones\*\*') { $enVersiones = $true; continue }
    if ($enVersiones -and $l -match '^\| (\d+\.\d+) \| ([^|]+) \| ([^|]+) \|$') { $versiones += , @($Matches[1], $Matches[2].Trim(), $Matches[3].Trim()) }
    if ($enVersiones -and $l -match '^---') { break }
}
$inicioTabla = $documento.IndexOf("<w:tbl>", $documento.IndexOf("CONTROL DE VERSIONES"))
$finTabla = $documento.IndexOf("</w:tbl>", $inicioTabla)
$tabla = $documento.Substring($inicioTabla, $finTabla - $inicioTabla)
$filas = [regex]::Matches($tabla, '<w:tr[ >].*?</w:tr>')
$filaVacia = $filas[$filas.Count - 1].Value
$nuevasFilas = ($versiones | ForEach-Object {
    $valores = $_
    $i = 0
    [regex]::Replace($filaVacia, '<w:tc>.*?</w:tc>', {
        param($celda)
        $texto = Escapar $valores[$script:i]
        $script:i++
        $celda.Value -replace '</w:p>', "<w:r><w:rPr><w:sz w:val=`"18`"/></w:rPr><w:t xml:space=`"preserve`">$texto</w:t></w:r></w:p>"
    })
}) -join ""
$tabla = $tabla.Replace($filaVacia, $nuevasFilas)
$documento = $documento.Substring(0, $inicioTabla) + $tabla + $documento.Substring($finTabla)

# ---------- Listas: viñetas y números ----------

$numeracion = [IO.File]::ReadAllText((Join-Path $trabajo "word\numbering.xml"))
$abstractos = @"
<w:abstractNum w:abstractNumId="900"><w:multiLevelType w:val="hybridMultilevel"/><w:lvl w:ilvl="0"><w:start w:val="1"/><w:numFmt w:val="bullet"/><w:lvlText w:val="•"/><w:lvlJc w:val="left"/><w:pPr><w:ind w:left="720" w:hanging="360"/></w:pPr><w:rPr><w:rFonts w:ascii="Symbol" w:hAnsi="Symbol" w:hint="default"/></w:rPr></w:lvl></w:abstractNum>
<w:abstractNum w:abstractNumId="901"><w:multiLevelType w:val="hybridMultilevel"/><w:lvl w:ilvl="0"><w:start w:val="1"/><w:numFmt w:val="decimal"/><w:lvlText w:val="%1."/><w:lvlJc w:val="left"/><w:pPr><w:ind w:left="720" w:hanging="360"/></w:pPr></w:lvl></w:abstractNum>
"@
$listasNumeradas = 0
$nums = New-Object System.Collections.Generic.List[string]
$nums.Add('<w:num w:numId="900"><w:abstractNumId w:val="900"/></w:num>')
function NuevaListaNumerada {
    $script:listasNumeradas++
    $id = 900 + $script:listasNumeradas
    $script:nums.Add("<w:num w:numId=`"$id`"><w:abstractNumId w:val=`"901`"/><w:lvlOverride w:ilvl=`"0`"><w:startOverride w:val=`"1`"/></w:lvlOverride></w:num>")
    $id
}

# ---------- Imágenes ----------

$relaciones = [IO.File]::ReadAllText((Join-Path $trabajo "word\_rels\document.xml.rels"))
$imagenes = 0
function Imagen([string]$ruta, [double]$anchoCm) {
    $script:imagenes++
    $n = $script:imagenes
    $origen = Join-Path $docs $ruta
    $extension = [IO.Path]::GetExtension($origen).TrimStart(".").ToLower()
    $media = Join-Path $trabajo "word\media"
    New-Item -ItemType Directory -Force $media | Out-Null
    Copy-Item $origen (Join-Path $media "memoria$n.$extension")
    $script:relaciones = $script:relaciones.Replace("</Relationships>", "<Relationship Id=`"rIdMem$n`" Type=`"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image`" Target=`"media/memoria$n.$extension`"/></Relationships>")
    $bmp = [System.Drawing.Image]::FromFile($origen)
    $cx = [long]($anchoCm * $EMU_POR_CM)
    $cy = [long]($cx * $bmp.Height / $bmp.Width)
    $bmp.Dispose()
    "<w:r><w:drawing><wp:inline distT=`"0`" distB=`"0`" distL=`"114300`" distR=`"114300`"><wp:extent cx=`"$cx`" cy=`"$cy`"/><wp:docPr id=`"$(1000 + $n)`" name=`"Imagen $n`"/><a:graphic xmlns:a=`"http://schemas.openxmlformats.org/drawingml/2006/main`"><a:graphicData uri=`"http://schemas.openxmlformats.org/drawingml/2006/picture`"><pic:pic xmlns:pic=`"http://schemas.openxmlformats.org/drawingml/2006/picture`"><pic:nvPicPr><pic:cNvPr id=`"$(1000 + $n)`" name=`"memoria$n.$extension`"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed=`"rIdMem$n`"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x=`"0`" y=`"0`"/><a:ext cx=`"$cx`" cy=`"$cy`"/></a:xfrm><a:prstGeom prst=`"rect`"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r>"
}

# ---------- Tablas ----------

function Tabla([string[]]$filasMd) {
    $celdas = $filasMd | Where-Object { $_ -notmatch '^\|\s*-' } | ForEach-Object { ,(($_.Trim().Trim('|') -split '\|') | ForEach-Object { $_.Trim() }) }
    $columnas = $celdas[0].Count
    $ancho = [int]($ANCHO_TEXTO / $columnas)
    $borde = '<w:top w:val="single" w:sz="4" w:color="BFBFBF"/><w:left w:val="single" w:sz="4" w:color="BFBFBF"/><w:bottom w:val="single" w:sz="4" w:color="BFBFBF"/><w:right w:val="single" w:sz="4" w:color="BFBFBF"/><w:insideH w:val="single" w:sz="4" w:color="BFBFBF"/><w:insideV w:val="single" w:sz="4" w:color="BFBFBF"/>'
    $xml = "<w:tbl><w:tblPr><w:tblW w:w=`"$ANCHO_TEXTO`" w:type=`"dxa`"/><w:tblBorders>$borde</w:tblBorders><w:tblLayout w:type=`"autofit`"/><w:tblCellMar><w:left w:w=`"80`" w:type=`"dxa`"/><w:right w:w=`"80`" w:type=`"dxa`"/></w:tblCellMar></w:tblPr><w:tblGrid>"
    $xml += ("<w:gridCol w:w=`"$ancho`"/>" * $columnas) + "</w:tblGrid>"
    for ($f = 0; $f -lt $celdas.Count; $f++) {
        $cabecera = $f -eq 0
        $xml += "<w:tr>" + $(if ($cabecera) { "<w:trPr><w:tblHeader/></w:trPr>" } else { "" })
        foreach ($c in $celdas[$f]) {
            $sombra = if ($cabecera) { "<w:shd w:val=`"clear`" w:color=`"auto`" w:fill=`"E7E6E6`"/>" } else { "" }
            $texto = if ($cabecera) { "**$c**" } else { $c }
            $xml += "<w:tc><w:tcPr><w:tcW w:w=`"$ancho`" w:type=`"dxa`"/>$sombra</w:tcPr><w:p><w:pPr><w:spacing w:before=`"40`" w:after=`"40`"/><w:ind w:left=`"0`" w:firstLine=`"0`"/></w:pPr>$(Runs $texto '<w:sz w:val="18"/>')</w:p></w:tc>"
        }
        $xml += "</w:tr>"
    }
    $xml + "</w:tbl><w:p/>"
}

# ---------- El cuerpo de la memoria ----------

$cuerpo = New-Object System.Text.StringBuilder
$i = [array]::IndexOf($lineas, ($lineas | Where-Object { $_ -match '^## 1\. ' } | Select-Object -First 1))
$primerTitulo = $true
$listaActual = $null
while ($i -lt $lineas.Count) {
    $l = $lineas[$i]
    if ($l -notmatch '^(\d+)\. ' -and $l -notmatch '^- ') { $listaActual = $null }
    if ($l -match '^```') {
        $i++
        while ($i -lt $lineas.Count -and $lineas[$i] -notmatch '^```') {
            $codigo = Escapar $lineas[$i]
            [void]$cuerpo.Append("<w:p><w:pPr><w:shd w:val=`"clear`" w:color=`"auto`" w:fill=`"F2F2F2`"/><w:spacing w:before=`"0`" w:after=`"0`" w:line=`"240`" w:lineRule=`"auto`"/><w:ind w:left=`"0`" w:firstLine=`"0`"/></w:pPr><w:r><w:rPr><w:rFonts w:ascii=`"Consolas`" w:hAnsi=`"Consolas`"/><w:sz w:val=`"15`"/></w:rPr><w:t xml:space=`"preserve`">$codigo</w:t></w:r></w:p>")
            $i++
        }
        [void]$cuerpo.Append("<w:p/>")
    } elseif ($l -match '^## (.+)$') {
        $salto = if ($primerTitulo) { "" } else { "<w:pageBreakBefore/>" }
        $primerTitulo = $false
        [void]$cuerpo.Append((Parrafo $Matches[1] "<w:pStyle w:val=`"Ttulo1`"/>$salto"))
    } elseif ($l -match '^### (.+)$') {
        [void]$cuerpo.Append((Parrafo $Matches[1] '<w:pStyle w:val="Ttulo2"/>'))
    } elseif ($l -match '^\|') {
        $filasMd = @()
        while ($i -lt $lineas.Count -and $lineas[$i] -match '^\|') { $filasMd += $lineas[$i]; $i++ }
        [void]$cuerpo.Append((Tabla $filasMd))
        continue
    } elseif ($l -match '^!\[(.+)\]\((.+)\)$') {
        $pie = $Matches[1]
        $rutas = $Matches[2] -split '\|'
        $ancho = if ($rutas.Count -gt 1) { 6.2 } elseif ($rutas[0] -match 'movil') { 7 } else { 16 }
        $dibujos = ($rutas | ForEach-Object { Imagen $_ $ancho }) -join "<w:r><w:t xml:space=`"preserve`">   </w:t></w:r>"
        [void]$cuerpo.Append("<w:p><w:pPr><w:keepNext/><w:ind w:left=`"0`" w:firstLine=`"0`"/><w:jc w:val=`"center`"/></w:pPr>$dibujos</w:p>")
        [void]$cuerpo.Append("<w:p><w:pPr><w:spacing w:after=`"240`"/><w:ind w:left=`"0`" w:firstLine=`"0`"/><w:jc w:val=`"center`"/></w:pPr>$(Runs $pie '<w:i/><w:sz w:val="18"/>')</w:p>")
    } elseif ($l -match '^- (.+)$') {
        [void]$cuerpo.Append((Parrafo $Matches[1] '<w:numPr><w:ilvl w:val="0"/><w:numId w:val="900"/></w:numPr><w:spacing w:after="60"/>'))
    } elseif ($l -match '^(\d+)\. (.+)$') {
        if ($null -eq $listaActual) { $listaActual = NuevaListaNumerada }
        [void]$cuerpo.Append((Parrafo $Matches[2] "<w:numPr><w:ilvl w:val=`"0`"/><w:numId w:val=`"$listaActual`"/></w:numPr><w:spacing w:after=`"60`"/>"))
    } elseif ($l.Trim() -ne "" -and $l -notmatch '^---') {
        [void]$cuerpo.Append((Parrafo $l))
    }
    $i++
}

# ---------- Montar el documento ----------

$finIndice = $documento.IndexOf("</w:sdt>", $documento.IndexOf("Índice:")) + "</w:sdt>".Length
$seccionFinal = $documento.Substring($documento.LastIndexOf("<w:sectPr"))
$documento = $documento.Substring(0, $finIndice) + $cuerpo.ToString() + $seccionFinal
# Espacios de nombres de las imágenes, por si la plantilla no los declara
foreach ($ns in @('xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"', 'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"')) {
    if (-not $documento.Contains($ns)) { $documento = $documento.Replace("<w:document ", "<w:document $ns ") }
}
[IO.File]::WriteAllText((Join-Path $trabajo "word\document.xml"), $documento, $utf8)

$numeracion = $numeracion.Replace("<w:num ", "$abstractos<w:num ")
$numeracion = $numeracion.Replace("</w:numbering>", ($nums -join "") + "</w:numbering>")
[IO.File]::WriteAllText((Join-Path $trabajo "word\numbering.xml"), $numeracion, $utf8)
[IO.File]::WriteAllText((Join-Path $trabajo "word\_rels\document.xml.rels"), $relaciones, $utf8)

$tipos = [IO.File]::ReadAllText((Join-Path $trabajo "[Content_Types].xml"))
if (-not $tipos.Contains('Extension="jpg"')) { $tipos = $tipos.Replace("<Default ", '<Default Extension="jpg" ContentType="image/jpeg"/><Default ') }
[IO.File]::WriteAllText((Join-Path $trabajo "[Content_Types].xml"), $tipos, $utf8)

# Word actualiza el índice al abrir el documento
$ajustes = [IO.File]::ReadAllText((Join-Path $trabajo "word\settings.xml"))
# updateFields tiene su sitio en settings.xml: justo antes de hdrShapeDefaults, footnotePr, endnotePr o compat
if (-not $ajustes.Contains("w:updateFields")) {
    $siguiente = @("<w:hdrShapeDefaults", "<w:footnotePr", "<w:endnotePr", "<w:compat") | Where-Object { $ajustes.Contains($_) } | Select-Object -First 1
    $ajustes = $ajustes.Replace($siguiente, "<w:updateFields w:val=`"true`"/>$siguiente")
}
[IO.File]::WriteAllText((Join-Path $trabajo "word\settings.xml"), $ajustes, $utf8)

$core = [IO.File]::ReadAllText((Join-Path $trabajo "docProps\core.xml"))
$core = $core -replace '<dc:creator>[^<]*</dc:creator>|<dc:creator\s*/>', '' -replace '<cp:lastModifiedBy>[^<]*</cp:lastModifiedBy>|<cp:lastModifiedBy\s*/>', '' -replace '<dc:title>[^<]*</dc:title>|<dc:title\s*/>', ''
$core = $core.Replace("</cp:coreProperties>", "<dc:title>$(Escapar $titulo)</dc:title><dc:creator>$(Escapar $alumno)</dc:creator><cp:lastModifiedBy>$(Escapar $alumno)</cp:lastModifiedBy></cp:coreProperties>")
[IO.File]::WriteAllText((Join-Path $trabajo "docProps\core.xml"), $core, $utf8)

# El zip, sin entradas de carpeta
if (Test-Path $salida) { Remove-Item $salida -Force }
$zip = [IO.Compression.ZipFile]::Open($salida, "Create")
try {
    Get-ChildItem $trabajo -Recurse -File | ForEach-Object {
        $nombre = $_.FullName.Substring($trabajo.Length + 1).Replace("\", "/")
        [void][IO.Compression.ZipFileExtensions]::CreateEntryFromFile($zip, $_.FullName, $nombre)
    }
} finally { $zip.Dispose() }
Remove-Item $trabajo -Recurse -Force
Write-Host "Memoria generada: $salida ($imagenes imágenes, $listasNumeradas listas numeradas)"
