<#
.SYNOPSIS
  Corre la coleccion de Postman (docs/api/FORM-TL-03.postman_collection.json) con newman, varias veces,
  y guarda una fila por peticion en data/postman_pruebas.csv: iteracion, peticion, metodo, ruta,
  codigo esperado, codigo obtenido, milisegundos y pruebas que pasaron o fallaron.
  De ahi sale la tabla de pruebas del informe.
  El JSON completo de newman NO se guarda en el repositorio: trae el token y las contrasenas de prueba.
  newman corre en su contenedor oficial dentro de la red "frontal": no hace falta instalar Node.
.EXAMPLE
  .\experimentos\pruebas-postman.ps1                 # 5 iteraciones de los 3 flujos
  .\experimentos\pruebas-postman.ps1 -Iteraciones 3
#>
param([int]$Iteraciones = 5)
. "$PSScriptRoot\comun.ps1"

Save-Entorno 'Postman'

# El JSON de newman va a una carpeta temporal fuera del repositorio y se borra al final.
$temporal = Join-Path $env:TEMP ("pe-u2-newman-" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Force $temporal | Out-Null
$coleccion = Join-Path $Raiz 'docs\api'

try {
    # El gateway admite 100 peticiones por minuto por IP (una cada 0,6 s, con rafagas de hasta 20).
    # Con 750 ms entre peticiones nunca se pasa del limite y no aparecen 429 en la prueba.
    docker run --rm --network "$($Proyecto)_frontal" -v "$($coleccion):/etc/newman/api:ro" -v "$($temporal):/etc/newman/salida" `
        postman/newman:6.1.3-alpine `
        run api/FORM-TL-03.postman_collection.json `
        --env-var baseUrl=http://gateway:8080 `
        -n $Iteraciones --delay-request 750 `
        --reporters cli,json --reporter-json-export salida/newman.json
    if ($LASTEXITCODE -ne 0) { Write-Host 'Hubo pruebas que fallaron: revisa la salida de arriba' }

    $corrida = Get-Content (Join-Path $temporal 'newman.json') -Raw -Encoding UTF8 | ConvertFrom-Json
    foreach ($e in $corrida.run.executions) {
        $i = [int]$e.cursor.iteration + 1
        $esperado = ''
        foreach ($a in $e.assertions) { if ($a.assertion -match '^C\S+digo (\d{3})$') { $esperado = $Matches[1] } }
        $fallidas = @($e.assertions | Where-Object { $_.error }).Count
        Add-FilaCsv 'postman_pruebas.csv' ([ordered]@{
            iteracion       = $i
            peticion        = $e.item.name
            metodo          = $e.request.method
            ruta            = '/' + ($e.request.url.path -join '/')
            codigo_esperado = $esperado
            codigo_obtenido = $e.response.code
            ms              = $e.response.responseTime
            pruebas_ok      = @($e.assertions).Count - $fallidas
            pruebas_fallidas = $fallidas
            equipo          = Get-Equipo
            usuario         = Get-Usuario
            fecha_hora      = Get-Ahora
        })
    }
    Write-Host "Listo: filas nuevas en data\postman_pruebas.csv"
} finally {
    Remove-Item -Recurse -Force $temporal -ErrorAction SilentlyContinue
}
