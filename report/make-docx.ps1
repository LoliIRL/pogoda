# Генератор отчёта .docx напрямую в формате OOXML (Word не требуется).
# Текст берётся из build-report.ps1 (секция с 1-го раздела до сохранения),
# поэтому править содержимое отчёта нужно только там.
#
# Запуск: powershell -ExecutionPolicy Bypass -File report\make-docx.ps1

param(
    [string]$Source = 'build-report.ps1',
    [string]$OutFile = ''
)

if ([string]::IsNullOrWhiteSpace($OutFile)) {
    $OutFile = Join-Path $PSScriptRoot 'Otchet_Pogoda_Kiselev.docx'
}

$ErrorActionPreference = 'Stop'
$imagesDir = Join-Path $PSScriptRoot 'images'
$repo = 'https://github.com/LoliIRL/pogoda/blob/main'
$src = Join-Path $PSScriptRoot $Source

$sb = New-Object System.Text.StringBuilder
$media = New-Object System.Collections.ArrayList
$imgCounter = 0

function XmlEsc {
    param([string]$s)
    return ($s -replace '&', '&amp;' -replace '<', '&lt;' -replace '>', '&gt;')
}

# 0 - влево, 1 - центр, 2 - вправо, 3 - по ширине
function JcVal {
    param([int]$align)
    switch ($align) {
        1 { 'center' }
        2 { 'right' }
        3 { 'both' }
        default { 'left' }
    }
}

function Add-P {
    param(
        [string]$text,
        [int]$align = 3,
        [int]$size = 14,
        [bool]$bold = $false,
        [bool]$italic = $false,
        [double]$spaceBefore = 0,
        [double]$spaceAfter = 0,
        [double]$firstLineIndent = 0,
        [string]$font = 'Times New Roman'
    )
    $jc = JcVal -align $align
    $before = [int]($spaceBefore * 20)
    $after = [int]($spaceAfter * 20)
    $fl = [int]($firstLineIndent * 567)
    $rpr = '<w:rFonts w:ascii="' + $font + '" w:hAnsi="' + $font + '"/><w:sz w:val="' + ($size * 2) + '"/>'
    if ($bold) { $rpr += '<w:b/>' }
    if ($italic) { $rpr += '<w:i/>' }
    $xml = '<w:p><w:pPr><w:jc w:val="' + $jc + '"/><w:spacing w:before="' + $before + '" w:after="' + $after + '" w:line="360" w:lineRule="auto"/><w:ind w:left="0" w:firstLine="' + $fl + '"/></w:pPr><w:r><w:rPr>' + $rpr + '</w:rPr><w:t xml:space="preserve">' + (XmlEsc $text) + '</w:t></w:r></w:p>'
    [void]$sb.Append($xml)
}

function Add-Heading {
    param([string]$text, [int]$size = 16)
    Add-P -text $text -align 0 -size $size -bold $true -spaceBefore 18 -spaceAfter 8
}

function Add-Bullet {
    param([string]$text)
    $rpr = '<w:rFonts w:ascii="Times New Roman" w:hAnsi="Times New Roman"/><w:sz w:val="28"/>'
    $xml = '<w:p><w:pPr><w:jc w:val="left"/><w:spacing w:before="0" w:after="0" w:line="360" w:lineRule="auto"/><w:ind w:left="709" w:hanging="360"/></w:pPr><w:r><w:rPr>' + $rpr + '</w:rPr><w:t xml:space="preserve">' + [char]0x2022 + ' ' + (XmlEsc $text) + '</w:t></w:r></w:p>'
    [void]$sb.Append($xml)
}

function Add-Mono {
    param([string]$text)
    Add-P -text $text -align 0 -size 10 -font 'Consolas' -spaceAfter 0
}

function Add-Link {
    param([string]$url)
    Add-P -text $url -align 0 -size 12 -spaceAfter 0
}

function Add-PageBreak {
    [void]$sb.Append('<w:p><w:r><w:br w:type="page"/></w:r></w:p>')
}

function Add-Image {
    param([string]$fileName, [string]$caption)
    $path = Join-Path $imagesDir $fileName
    if (Test-Path $path) {
        Add-Type -AssemblyName System.Drawing
        $img = [System.Drawing.Image]::FromFile($path)
        $imgW = $img.Width
        $imgH = $img.Height
        $img.Dispose()

        $script:imgCounter = $script:imgCounter + 1
        $idx = $script:imgCounter
        $cx = 2592000                                  # 7.2 см в EMU
        $cy = [int]($cx * $imgH / $imgW)
        [void]$media.Add(@{ name = $fileName; rid = ('rId' + $idx); idx = $idx; cx = $cx; cy = $cy })

        $drawing = '<w:p><w:pPr><w:jc w:val="center"/><w:spacing w:before="120" w:after="60"/></w:pPr><w:r><w:drawing>' +
            '<wp:inline distT="0" distB="0" distL="0" distR="0">' +
            '<wp:extent cx="' + $cx + '" cy="' + $cy + '"/>' +
            '<wp:docPr id="' + $idx + '" name="Picture ' + $idx + '"/>' +
            '<a:graphic xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main">' +
            '<a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">' +
            '<pic:pic xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">' +
            '<pic:nvPicPr><pic:cNvPr id="' + $idx + '" name="' + $fileName + '"/><pic:cNvPicPr/></pic:nvPicPr>' +
            '<pic:blipFill><a:blip r:embed="rId' + $idx + '"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>' +
            '<pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="' + $cx + '" cy="' + $cy + '"/></a:xfrm>' +
            '<a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr>' +
            '</pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>'
        [void]$sb.Append($drawing)
        Add-P -text $caption -align 1 -size 12 -italic $true -spaceAfter 12
    } else {
        Add-P -text ('[ МЕСТО ДЛЯ СКРИНШОТА: ' + $caption + ' — положите файл ' + $fileName + ' в report\images\ ]') -align 1 -size 12 -italic $true -spaceAfter 12
    }
}

# ===================== ВЫПОЛНЕНИЕ СОДЕРЖИМОГО ОТЧЁТА =====================
# Берём часть build-report.ps1 от титульного листа до блока сохранения
# и выполняем её нашими функциями, которые собирают OOXML.
$content = Get-Content -Raw -Encoding UTF8 $src
$startMarker = '# ===================== ТИТУЛЬНЫЙ ЛИСТ ====================='
$endMarker = '# ===================== СОХРАНЕНИЕ ====================='
$si = $content.IndexOf($startMarker)
$ei = $content.IndexOf($endMarker)
if ($si -lt 0 -or $ei -lt 0 -or $ei -le $si) {
    throw 'Не найдены маркеры разделов в build-report.ps1'
}
$bodyScript = $content.Substring($si, $ei - $si)
Invoke-Expression $bodyScript

# ===================== СБОРКА ПАКЕТА .DOCX =====================
$bodyXml = $sb.ToString()

$sectPr = '<w:sectPr><w:pgSz w:w="11906" w:h="16838"/>' +
    '<w:pgMar w:top="1134" w:right="851" w:bottom="1134" w:left="1701" w:header="708" w:footer="708" w:gutter="0"/>' +
    '<w:cols w:space="708"/><w:docGrid w:linePitch="360"/></w:sectPr>'

$documentXml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
    '<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" ' +
    'xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" ' +
    'xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" ' +
    'xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" ' +
    'xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">' +
    '<w:body>' + $bodyXml + $sectPr + '</w:body></w:document>'

$contentTypes = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
    '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">' +
    '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>' +
    '<Default Extension="xml" ContentType="application/xml"/>' +
    '<Default Extension="png" ContentType="image/png"/>' +
    '<Default Extension="jpg" ContentType="image/jpeg"/>' +
    '<Default Extension="jpeg" ContentType="image/jpeg"/>' +
    '<Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>' +
    '</Types>'

$rootRels = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?>' +
    '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">' +
    '<Relationship Id="rIdRoot" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>' +
    '</Relationships>'

$utf8 = New-Object System.Text.UTF8Encoding($false)
function Get-Bytes {
    param([string]$s)
    return $utf8.GetBytes($s)
}

$zipPath = $OutFile + '.zip'
if (Test-Path $zipPath) { Remove-Item $zipPath -Force }

Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$fs = [System.IO.File]::Open($zipPath, [System.IO.FileMode]::Create)
$archive = New-Object System.IO.Compression.ZipArchive($fs, [System.IO.Compression.ZipArchiveMode]::Create)

function Add-Entry {
    param([string]$name, [byte[]]$bytes)
    $entry = $archive.CreateEntry($name, [System.IO.Compression.CompressionLevel]::Optimal)
    $stream = $entry.Open()
    $stream.Write($bytes, 0, $bytes.Length)
    $stream.Dispose()
}

# ВАЖНО: имена частей пакета пишутся только через прямой слэш
Add-Entry -name '[Content_Types].xml' -bytes (Get-Bytes $contentTypes)
Add-Entry -name '_rels/.rels' -bytes (Get-Bytes $rootRels)
Add-Entry -name 'word/document.xml' -bytes (Get-Bytes $documentXml)

if ($media.Count -gt 0) {
    $relsXml = '<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
    foreach ($m in $media) {
        $relsXml += '<Relationship Id="' + $m.rid + '" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/' + $m.name + '"/>'
    }
    $relsXml += '</Relationships>'
    Add-Entry -name 'word/_rels/document.xml.rels' -bytes (Get-Bytes $relsXml)
    foreach ($m in $media) {
        Add-Entry -name ('word/media/' + $m.name) -bytes ([System.IO.File]::ReadAllBytes((Join-Path $imagesDir $m.name)))
    }
}

$archive.Dispose()
$fs.Dispose()

if (Test-Path $OutFile) { Remove-Item $OutFile -Force }
Move-Item -Path $zipPath -Destination $OutFile -Force

Write-Output ('OK: ' + $OutFile + ' (изображений: ' + $media.Count + ')')

