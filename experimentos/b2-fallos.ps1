<#
.SYNOPSIS
  Experimento B2: que pasa cuando falla una pieza del sistema.
    Escenario bd_detenida:   se detiene db-solicitudes. Se anota que responde el API (por el gateway),
                             que responde auth-service (que tiene su propia BD) y cuanto tarda el
                             healthcheck de resource-service en marcar unhealthy. Luego se vuelve a
                             encender la BD y se mide cuanto tarda el API en responder 200 otra vez.
    Escenario servicio_caido: el proceso de resource-service termina (kill 1 dentro del contenedor,
                             como si se cayera). Se mide cuanto tarda Docker en reiniciarlo
                             (restart: unless-stopped), cuanto hasta healthy y cuanto hasta que el API
                             responde 200.
  Escribe una fila por escenario y corrida en data/b2_fallos.csv. Los tiempos se cuentan desde la falla
  (bd_detenida: s_hasta_unhealthy) o desde la recuperacion (bd_detenida: s_hasta_healthy y
  s_hasta_api_200 se cuentan desde que se enciende la BD). Vacio = no aplica a ese escenario.
.EXAMPLE
  .\experimentos\b2-fallos.ps1                   # 5 repeticiones (lo que pide el enunciado)
#>
param([int]$Repeticiones = 5)
. "$PSScriptRoot\comun.ps1"

Save-Entorno 'B2'

$ids = Get-IdContenedor 'resource-service'
if ($ids.Count -ne 1) { throw "B2 se corre con 1 sola replica de resource-service (hay $($ids.Count))" }
$id = $ids[0]
if ((Wait-Salud $id 'healthy' 120) -lt 0) { throw 'resource-service no esta healthy: levanta el sistema primero' }

$token = Get-TokenPrueba
$solicitud = New-SolicitudPrueba $token
$ruta = "/api/v1/solicitudes/$solicitud"

# Pregunta al API cada segundo (el gateway admite 100 por minuto) hasta que responda 200.
function Wait-Api200([System.Diagnostics.Stopwatch]$Reloj, [int]$MaxSegundos = 180) {
    while ($Reloj.Elapsed.TotalSeconds -lt $MaxSegundos) {
        if ((Invoke-Api 'GET' $ruta $token).Codigo -eq 200) { return [math]::Round($Reloj.Elapsed.TotalSeconds, 3) }
        Start-Sleep -Seconds 1
    }
    -1
}

for ($corrida = 1; $corrida -le $Repeticiones; $corrida++) {
    Write-Host "Corrida $corrida de $Repeticiones"

    # ---------- Escenario 1: la BD de solicitudes se detiene ----------
    $reinicios = Get-Reinicios $id
    Invoke-Compose stop db-solicitudes
    $reloj = [System.Diagnostics.Stopwatch]::StartNew()
    $durante = Invoke-Api 'GET' $ruta $token
    $auth = Invoke-Api 'GET' '/api/auth/validate' $token
    $hastaUnhealthy = Wait-Salud $id 'unhealthy' 120 $reloj
    $despues = Invoke-Api 'GET' $ruta $token

    Invoke-Compose start db-solicitudes
    $reloj = [System.Diagnostics.Stopwatch]::StartNew()
    $hastaApi = Wait-Api200 $reloj
    $hastaHealthy = Wait-Salud $id 'healthy' 120 $reloj

    Add-FilaCsv 'b2_fallos.csv' ([ordered]@{
        corrida              = $corrida
        escenario            = 'bd_detenida'
        codigo_api_durante   = $durante.Codigo
        mensaje_api_durante  = $durante.Mensaje
        ms_api_durante       = $durante.Ms
        codigo_api_unhealthy = $despues.Codigo
        codigo_auth_durante  = $auth.Codigo
        s_hasta_unhealthy    = $hastaUnhealthy
        s_hasta_reinicio     = ''
        s_hasta_healthy      = $hastaHealthy
        s_hasta_api_200      = $hastaApi
        reinicios_docker     = (Get-Reinicios $id) - $reinicios
        equipo               = Get-Equipo
        usuario              = Get-Usuario
        fecha_hora           = Get-Ahora
    })
    Write-Host ("  BD detenida: API {0} ({1} ms), auth {2}, unhealthy a los {3} s; vuelve a 200 a los {4} s de encender la BD" -f `
        $durante.Codigo, $durante.Ms, $auth.Codigo, $hastaUnhealthy, $hastaApi)

    # ---------- Escenario 2: el proceso de resource-service se cae ----------
    $reinicios = Get-Reinicios $id
    $inicioAnterior = docker inspect -f '{{.State.StartedAt}}' $id
    docker exec $id kill 1 | Out-Null
    $reloj = [System.Diagnostics.Stopwatch]::StartNew()
    $durante = Invoke-Api 'GET' $ruta $token
    $hastaReinicio = -1
    while ($reloj.Elapsed.TotalSeconds -lt 120) {
        $estado = docker inspect -f '{{.State.Status}}|{{.State.StartedAt}}' $id
        $partes = $estado -split '\|'
        if ($partes[0] -eq 'running' -and $partes[1] -ne $inicioAnterior) {
            $hastaReinicio = [math]::Round($reloj.Elapsed.TotalSeconds, 3); break
        }
        Start-Sleep -Milliseconds 200
    }
    $hastaHealthy = Wait-Salud $id 'healthy' 180 $reloj
    $hastaApi = Wait-Api200 $reloj

    Add-FilaCsv 'b2_fallos.csv' ([ordered]@{
        corrida              = $corrida
        escenario            = 'servicio_caido'
        codigo_api_durante   = $durante.Codigo
        mensaje_api_durante  = $durante.Mensaje
        ms_api_durante       = $durante.Ms
        codigo_api_unhealthy = ''
        codigo_auth_durante  = ''
        s_hasta_unhealthy    = ''
        s_hasta_reinicio     = $hastaReinicio
        s_hasta_healthy      = $hastaHealthy
        s_hasta_api_200      = $hastaApi
        reinicios_docker     = (Get-Reinicios $id) - $reinicios
        equipo               = Get-Equipo
        usuario              = Get-Usuario
        fecha_hora           = Get-Ahora
    })
    Write-Host ("  Servicio caido: API {0}; Docker lo reinicia a los {1} s, healthy a los {2} s, API 200 a los {3} s" -f `
        $durante.Codigo, $hastaReinicio, $hastaHealthy, $hastaApi)
}
Write-Host "Listo: filas nuevas en data\b2_fallos.csv"
