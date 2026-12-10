<#
.SYNOPSIS
  Genera la tabla (docs/tablas/) y la figura (analysis/graficos/) de UN experimento a partir de sus CSV de data/,
  sin instalar Python: corre analysis/analizar.py dentro de un contenedor (imagen pe-u2/analisis).
  Cada integrante corre solo la suya, asi nadie toca los archivos de otro:
    Steffanny -> b1     Mario -> b2     Dayver -> b3     Luis -> pruebas
  Al final, Mario corre "entorno" y "sumas" (tabla de maquinas y data/SHA256SUMS).
.EXAMPLE
  .\experimentos\analizar.ps1 b1
  .\experimentos\analizar.ps1 entorno
  .\experimentos\analizar.ps1 sumas
#>
param(
    [Parameter(Mandatory = $true, Position = 0)]
    [ValidateSet('b1', 'b2', 'b3', 'pruebas', 'entorno', 'sumas', 'todo')]
    [string]$Parte
)
$Raiz = Split-Path $PSScriptRoot -Parent
$imagen = 'pe-u2/analisis:1.0'

docker build -q -t $imagen (Join-Path $Raiz 'analysis') | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'No se pudo construir la imagen del analisis (Docker Desktop esta abierto?)' }

switch ($Parte) {
    'sumas' { $orden = @('analysis/sumas.py') }
    'todo'  { $orden = @('analysis/analizar.py') }
    default { $orden = @('analysis/analizar.py', '--solo', $Parte) }
}
docker run --rm -v "$($Raiz):/repo" $imagen @orden
if ($LASTEXITCODE -ne 0) { throw "El analisis fallo (parte $Parte): revisa el mensaje de arriba" }
