<#
.SYNOPSIS
  Experimento B3: 1 replica frente a 3 replicas de resource-service detras del balanceador (Nginx).
  Configuraciones (en este orden):
    1-replica-gateway   1 replica,  hey -> gateway:8081 -> resource-service
    1-replica-directo   1 replica,  hey -> resource-service:8002 (sin gateway: pregunta 3 de la guia)
    3-replicas-gateway  3 replicas, hey -> gateway:8081 -> 3 x resource-service (round robin)
  El puerto 8081 del gateway tiene las mismas rutas que el 8080 pero sin rate limit (con 100 por
  minuto, 500 solicitudes desde una sola IP saldrian casi todas 429). hey corre en un contenedor
  dentro de la red "frontal".
  Por cada configuracion: una corrida de calentamiento del mismo tamano (se descarta: la JVM de cada
  replica todavia esta compilando en caliente) y -Repeticiones corridas medidas.
  Cada corrida medida deja el CSV crudo de hey (una fila por solicitud) en data/b3/ y una fila en
  data/b3_corridas.csv. Los CSV de hey no se editan nunca.
.EXAMPLE
  .\experimentos\b3-carga.ps1                                  # 3 corridas, 500 solicitudes, 20 clientes
  .\experimentos\b3-carga.ps1 -Repeticiones 5 -Solicitudes 1000
#>
param(
    [int]$Repeticiones = 3,
    [int]$Solicitudes = 500,
    [int]$Concurrencia = 20
)
# hey reparte -n entre los -c clientes en partes iguales y descarta el resto: si no es divisible,
# mandaria menos solicitudes de las anotadas y el porcentaje de errores saldria mal.
if ($Concurrencia -lt 1 -or $Solicitudes -lt $Concurrencia -or ($Solicitudes % $Concurrencia) -ne 0) {
    throw "-Solicitudes ($Solicitudes) tiene que ser un multiplo de -Concurrencia ($Concurrencia)"
}
. "$PSScriptRoot\comun.ps1"

$imagenHey = 'pe-u2/hey:0.1.4'
$carpeta = Join-Path $Datos 'b3'
New-Item -ItemType Directory -Force $carpeta | Out-Null
$red = "$($Proyecto)_frontal"

Save-Entorno 'B3'

Write-Host 'Construyendo la imagen de hey (solo la primera vez tarda)...'
docker build -q -t $imagenHey (Join-Path $PSScriptRoot 'hey') | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'No se pudo construir la imagen de hey' }

$token = Get-TokenPrueba
$solicitud = New-SolicitudPrueba $token
$ruta = "/api/v1/solicitudes/$solicitud"

function Set-Replicas([int]$Cantidad) {
    Invoke-Compose up -d --no-deps --no-recreate --scale "resource-service=$Cantidad" resource-service
    foreach ($id in (Get-IdContenedor 'resource-service')) {
        if ((Wait-Salud $id 'healthy' 180) -lt 0) { throw "La replica $id no quedo healthy" }
    }
    # Nginx vuelve a consultar el DNS de Docker cada 5 s: se espera a que vea todas las replicas.
    Start-Sleep -Seconds 10
}

function Invoke-Hey([string]$Url, [int]$N, [string]$Salida) {
    $comando = "docker run --rm --network $red $imagenHey -n $N -c $Concurrencia " +
               "-H ""Authorization: Bearer $token"" -o csv $Url > ""$Salida"""
    # cmd /c guarda la salida de hey byte por byte (PowerShell 5.1 la pasaria a UTF-16).
    cmd /c $comando
    if ($LASTEXITCODE -ne 0) { throw "hey fallo contra $Url" }
}

$configuraciones = @(
    @{ Nombre = '1-replica-gateway';  Replicas = 1; Url = "http://gateway:8081$ruta" },
    @{ Nombre = '1-replica-directo';  Replicas = 1; Url = "http://resource-service:8002$ruta" },
    @{ Nombre = '3-replicas-gateway'; Replicas = 3; Url = "http://gateway:8081$ruta" }
)

try {
    foreach ($c in $configuraciones) {
        Write-Host "Configuracion $($c.Nombre)"
        Set-Replicas $c.Replicas
        $descarte = Join-Path $env:TEMP 'pe-u2-calentamiento.csv'
        Invoke-Hey $c.Url $Solicitudes $descarte
        Remove-Item $descarte -ErrorAction SilentlyContinue

        for ($corrida = 1; $corrida -le $Repeticiones; $corrida++) {
            $marca = (Get-Date).ToString('yyyyMMdd-HHmmss')
            $nombre = "$($c.Nombre)_$(Get-Equipo)_$marca`_r$corrida.csv"
            Invoke-Hey $c.Url $Solicitudes (Join-Path $carpeta $nombre)
            Add-FilaCsv 'b3_corridas.csv' ([ordered]@{
                configuracion = $c.Nombre
                replicas      = $c.Replicas
                gateway       = ($c.Url -like 'http://gateway*')
                corrida       = $corrida
                solicitudes   = $Solicitudes
                concurrencia  = $Concurrencia
                archivo       = "b3/$nombre"
                equipo        = Get-Equipo
                usuario       = Get-Usuario
                fecha_hora    = Get-Ahora
            })
            Write-Host "  corrida $corrida -> data\b3\$nombre"
        }
    }
} finally {
    # El sistema vuelve a quedar con 1 replica.
    Set-Replicas 1
}
Write-Host 'Listo: CSV crudos en data\b3\ e indice en data\b3_corridas.csv'
