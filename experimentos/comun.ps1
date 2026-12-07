# Funciones comunes de los experimentos B1, B2 y B3.
# Cada script las carga con:   . "$PSScriptRoot\comun.ps1"
# Funciona en Windows PowerShell 5.1 y en PowerShell 7.

# 'Continue' y no 'Stop': en PowerShell 5.1 cualquier aviso de docker por stderr cortaría el script.
# Los errores de verdad se revisan con $LASTEXITCODE y se lanzan con throw.
$ErrorActionPreference = 'Continue'
$Raiz = Split-Path $PSScriptRoot -Parent
$Datos = Join-Path $Raiz 'data'
$Compose = Join-Path $Raiz 'docker-compose.yml'
$Proyecto = 'pe-u2'
New-Item -ItemType Directory -Force $Datos | Out-Null
Add-Type -AssemblyName System.Net.Http

# ---------- .env ----------
function Read-Env {
    $archivo = Join-Path $Raiz '.env'
    if (-not (Test-Path $archivo)) { throw "Falta el archivo .env en $Raiz (copia .env.example como .env)" }
    $valores = @{}
    foreach ($linea in Get-Content $archivo) {
        if ($linea -match '^\s*([A-Z_][A-Z0-9_]*)\s*=\s*(.*)$') { $valores[$Matches[1]] = $Matches[2].Trim() }
    }
    $valores
}
$Config = Read-Env
$PuertoGateway = if ($Config['GATEWAY_PUERTO']) { $Config['GATEWAY_PUERTO'] } else { '8080' }
$UrlGateway = "http://localhost:$PuertoGateway"

# ---------- Quién, dónde y cuándo (va en cada fila de CSV) ----------
function Get-Equipo { $env:COMPUTERNAME }
function Get-Usuario { $env:USERNAME }
function Get-Ahora { (Get-Date).ToString('yyyy-MM-ddTHH:mm:ss.fffzzz') }

# Agrega una fila a un CSV de /data (UTF-8 sin BOM, encabezado solo la primera vez). Nunca borra filas.
function Add-FilaCsv([string]$Nombre, [System.Collections.Specialized.OrderedDictionary]$Fila) {
    $ruta = Join-Path $Datos $Nombre
    $utf8 = New-Object System.Text.UTF8Encoding($false)
    $celdas = foreach ($v in $Fila.Values) {
        $t = [string]$v
        if ($t -match '[",\r\n]') { '"' + $t.Replace('"', '""') + '"' } else { $t }
    }
    if (-not (Test-Path $ruta)) {
        [IO.File]::WriteAllText($ruta, (($Fila.Keys -join ',') + "`n"), $utf8)
    }
    [IO.File]::AppendAllText($ruta, (($celdas -join ',') + "`n"), $utf8)
}

# Protocolo: SO, CPU, RAM y versión de Docker de la máquina donde se mide.
# Un archivo por máquina (data/entorno_<EQUIPO>.csv) para que dos integrantes nunca choquen en el mismo archivo.
function Save-Entorno([string]$Experimento) {
    $so = Get-CimInstance Win32_OperatingSystem
    $cpu = Get-CimInstance Win32_Processor | Select-Object -First 1
    $fila = [ordered]@{
        experimento   = $Experimento
        equipo        = Get-Equipo
        usuario       = Get-Usuario
        fecha_hora    = Get-Ahora
        so            = "$($so.Caption) $($so.Version)"
        cpu           = $cpu.Name.Trim()
        nucleos       = $cpu.NumberOfCores
        hilos         = $cpu.NumberOfLogicalProcessors
        ram_gb        = [math]::Round($so.TotalVisibleMemorySize / 1MB, 1)
        docker        = (docker version --format '{{.Server.Version}}')
        docker_cpus   = (docker info --format '{{.NCPU}}')
        docker_ram_gb = [math]::Round([double](docker info --format '{{.MemTotal}}') / 1GB, 1)
    }
    Add-FilaCsv "entorno_$(Get-Equipo).csv" $fila
    Write-Host ("Equipo {0} ({1}), {2}, {3} GB RAM, Docker {4}" -f $fila.equipo, $fila.usuario, $fila.cpu, $fila.ram_gb, $fila.docker)
}

# ---------- Docker ----------
function Invoke-Compose {
    & docker compose -f $Compose -p $Proyecto @args
    if ($LASTEXITCODE -ne 0) { throw "docker compose $args fallo (codigo $LASTEXITCODE)" }
}

# Devuelve siempre una lista (la coma evita que PowerShell convierta una lista de 1 en un texto suelto).
function Get-IdContenedor([string]$Servicio) {
    return , @(docker compose -f $Compose -p $Proyecto ps -q $Servicio | Where-Object { $_ })
}

# healthy, unhealthy, starting (o el estado del contenedor si no tiene healthcheck)
function Get-Salud([string]$Id) {
    $s = docker inspect -f '{{if .State.Health}}{{.State.Health.Status}}{{else}}{{.State.Status}}{{end}}' $Id 2>$null
    if ($LASTEXITCODE -ne 0) { return 'no-existe' }
    $s
}

function Get-Reinicios([string]$Id) { [int](docker inspect -f '{{.RestartCount}}' $Id) }

# Espera hasta que el contenedor tenga el estado pedido. Devuelve los segundos que pasaron (o -1).
function Wait-Salud([string]$Id, [string]$Estado = 'healthy', [int]$MaxSegundos = 180,
                    [System.Diagnostics.Stopwatch]$Reloj = $null) {
    if (-not $Reloj) { $Reloj = [System.Diagnostics.Stopwatch]::StartNew() }
    while ($Reloj.Elapsed.TotalSeconds -lt $MaxSegundos) {
        if ((Get-Salud $Id) -eq $Estado) { return [math]::Round($Reloj.Elapsed.TotalSeconds, 3) }
        Start-Sleep -Milliseconds 200
    }
    -1
}

# ---------- HTTP (igual en PowerShell 5.1 y 7: no lanza error con 4xx o 5xx) ----------
$script:Http = New-Object System.Net.Http.HttpClient
$script:Http.Timeout = [TimeSpan]::FromSeconds(15)

function Invoke-Api([string]$Metodo, [string]$Ruta, [string]$Token = '', $Cuerpo = $null) {
    $pedido = New-Object System.Net.Http.HttpRequestMessage ([System.Net.Http.HttpMethod]::new($Metodo)), "$UrlGateway$Ruta"
    if ($Token) { $pedido.Headers.Add('Authorization', "Bearer $Token") }
    if ($null -ne $Cuerpo) {
        $json = $Cuerpo | ConvertTo-Json -Compress
        $pedido.Content = New-Object System.Net.Http.StringContent($json, [Text.Encoding]::UTF8, 'application/json')
    }
    $reloj = [System.Diagnostics.Stopwatch]::StartNew()
    try {
        $r = $script:Http.SendAsync($pedido).GetAwaiter().GetResult()
        $texto = $r.Content.ReadAsStringAsync().GetAwaiter().GetResult()
        $ms = [math]::Round($reloj.Elapsed.TotalMilliseconds, 1)
        $mensaje = ''
        $datos = $null
        # auth y notificaciones responden {status, data, message, timestamp}; resource-service responde como
        # dice el contrato: el objeto solo (Solicitud) o, en errores, un Problema (detail).
        try {
            $obj = $texto | ConvertFrom-Json
            $campos = @($obj.PSObject.Properties.Name)
            if ($campos -contains 'data') { $datos = $obj.data } else { $datos = $obj }
            if ($campos -contains 'detail') { $mensaje = $obj.detail } elseif ($campos -contains 'message') { $mensaje = $obj.message }
        } catch { $mensaje = $texto }
        [pscustomobject]@{ Codigo = [int]$r.StatusCode; Mensaje = $mensaje; Datos = $datos; Ms = $ms }
    } catch {
        [pscustomobject]@{ Codigo = 0; Mensaje = "sin respuesta: $($_.Exception.InnerException.Message)"; Datos = $null
                           Ms = [math]::Round($reloj.Elapsed.TotalMilliseconds, 1) }
    }
}

# Crea un usuario de prueba y devuelve su token. Por defecto ESTUDIANTE (el único rol que puede crear
# solicitudes según el contrato). La contraseña es aleatoria y no se guarda en ningún lado.
function Get-TokenPrueba([string]$Rol = 'ESTUDIANTE') {
    $correo = ('exp-' + (Get-Equipo) + '-' + [guid]::NewGuid().ToString('N').Substring(0, 6) + '@prueba.local').ToLower()
    $clave = [guid]::NewGuid().ToString('N')
    $r = Invoke-Api 'POST' '/api/auth/register' '' @{ correo = $correo; nombre = 'Usuario de experimento'; contrasena = $clave; rol = $Rol }
    if ($r.Codigo -ne 201) { throw "No se pudo registrar el usuario de prueba: $($r.Codigo) $($r.Mensaje)" }
    $r = Invoke-Api 'POST' '/api/auth/login' '' @{ correo = $correo; contrasena = $clave }
    if ($r.Codigo -ne 200) { throw "No se pudo iniciar sesion: $($r.Codigo) $($r.Mensaje)" }
    $r.Datos.token
}

# Crea una solicitud con los campos del contrato (SolicitudNueva) y devuelve su id (UUID).
function New-SolicitudPrueba([string]$Token) {
    $r = Invoke-Api 'POST' '/api/v1/solicitudes' $Token @{ periodo = 'SPA-2026-2027'; tituloTrabajo = 'Solicitud de prueba del experimento de PE-U2'; carrera = 'Software' }
    if ($r.Codigo -ne 201) { throw "No se pudo crear la solicitud de prueba: $($r.Codigo) $($r.Mensaje)" }
    $r.Datos.id
}
