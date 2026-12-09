
param([ValidateRange(3, 100)][int]$Repeticiones = 3)
. "$PSScriptRoot\comun.ps1"

$servicio = Join-Path $Raiz 'src\resource-service'
$archivoJava = Get-ChildItem (Join-Path $servicio 'src\main\java') -Recurse -Filter 'SolicitudesApplication.java' | Select-Object -First 1

if (-not $archivoJava) {
    throw 'No se encontro SolicitudesApplication.java'
}

$codigo = $archivoJava.FullName
$variantes = @(
    @{ Nombre = 'una-etapa';   Dockerfile = 'Dockerfile.una-etapa' },
    @{ Nombre = 'multi-etapa'; Dockerfile = 'Dockerfile' }
)

Save-Entorno 'B1'

# Las imagenes base se bajan antes y no se miden: B1 compara construcciones, no la velocidad de internet.
foreach ($base in 'maven:3.9.16-eclipse-temurin-21-alpine', 'eclipse-temurin:21.0.13.1_2-jre-alpine') {
    docker pull -q $base | Out-Null
}

# La base de datos de solicitudes tiene que estar sana para medir el arranque.
Invoke-Compose up -d db-solicitudes
$db = (Get-IdContenedor 'db-solicitudes')[0]
if ((Wait-Salud $db 'healthy' 60) -lt 0) { throw 'db-solicitudes no quedo healthy' }
$red = "$($Proyecto)_datos"
$entorno = @(
    '-e', 'DB_HOST=db-solicitudes', '-e', 'DB_NAME=solicitudes',
    '-e', "DB_USER=$($Config['DB_SOLICITUDES_USER'])", '-e', "DB_PASSWORD=$($Config['DB_SOLICITUDES_PASSWORD'])",
    '-e', "JWT_SECRET=$($Config['JWT_SECRET'])"
)

function Measure-Build([string]$Dockerfile, [string]$Etiqueta, [switch]$SinCache) {
    $opciones = @('build', '-q', '-f', (Join-Path $servicio $Dockerfile), '-t', $Etiqueta)
    if ($SinCache) { $opciones += '--no-cache' }
    $reloj = [System.Diagnostics.Stopwatch]::StartNew()
    & docker @opciones $servicio | Out-Null
    if ($LASTEXITCODE -ne 0) { throw "Fallo la construccion de $Etiqueta" }
    [math]::Round($reloj.Elapsed.TotalSeconds, 3)
}

$original = [IO.File]::ReadAllText($codigo)
try {
    for ($corrida = 1; $corrida -le $Repeticiones; $corrida++) {
        foreach ($v in $variantes) {
            $etiqueta = "pe-u2/resource-service:b1-$($v.Nombre)"
            Write-Host "Corrida $corrida de $Repeticiones, variante $($v.Nombre)"

            # 1) Construccion sin cache
            $sinCache = Measure-Build $v.Dockerfile $etiqueta -SinCache
            $tamano = [long](docker image inspect -f '{{.Size}}' $etiqueta)

            # 2) Modificar el codigo fuente sin alterar el comportamiento del servicio
            $marca = "// B1: corrida $corrida - $($v.Nombre)"
            [IO.File]::WriteAllText($codigo, "$original`r`n$marca`r`n")
            $conCache = Measure-Build $v.Dockerfile $etiqueta
            [IO.File]::WriteAllText($codigo, $original)

            # 3) Arranque hasta healthy (el HEALTHCHECK pregunta cada 1 s mientras arranca)
            docker rm -f pe-u2-b1 2>$null | Out-Null
            $reloj = [System.Diagnostics.Stopwatch]::StartNew()
            docker run -d --name pe-u2-b1 --network $red @entorno $etiqueta | Out-Null

            if ($LASTEXITCODE -ne 0) {
                throw "No se pudo iniciar el contenedor de $($v.Nombre)"
            }
            $arranque = Wait-Salud 'pe-u2-b1' 'healthy' 180 $reloj

            if ($arranque -lt 0) {
                docker logs pe-u2-b1
                throw "El contenedor de $($v.Nombre) no alcanzo el estado healthy"
            }
            docker rm -f pe-u2-b1 | Out-Null

            Add-FilaCsv 'b1_imagenes.csv' ([ordered]@{
                corrida            = $corrida
                variante           = $v.Nombre
                tamano_bytes       = $tamano
                s_build_sin_cache  = $sinCache
                s_build_con_cache  = $conCache
                s_arranque_healthy = $arranque
                equipo             = Get-Equipo
                usuario            = Get-Usuario
                fecha_hora         = Get-Ahora
            })
            Write-Host ("  {0:N1} MiB | sin cache {1} s | con cache {2} s | arranque {3} s" -f ($tamano / 1MB), $sinCache, $conCache, $arranque)
        }
    }
} finally {
    # Restaurar el codigo fuente original al finalizar.
    [IO.File]::WriteAllText($codigo, $original)
    docker rm -f pe-u2-b1 2>$null | Out-Null
}
Write-Host "Listo: filas nuevas en data\b1_imagenes.csv"
