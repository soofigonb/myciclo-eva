param(
    [switch]$ActualizarImagenes,
    [switch]$SoloValidar
)

$ErrorActionPreference = 'Stop'
$backend = Split-Path -Parent $PSScriptRoot
$config = Join-Path $backend 'docker-compose.yml'
$envFile = Join-Path $backend '.env'

if (-not (Test-Path -LiteralPath $envFile -PathType Leaf)) {
    throw 'Copia backend/.env.example a backend/.env y completa la configuración local.'
}

$composeArgs = @('--project-directory', $backend, '--env-file', $envFile, '-f', $config)
docker compose @composeArgs config --quiet
if ($LASTEXITCODE -ne 0) { throw 'No se pudo validar la configuración de Compose.' }

if ($SoloValidar) {
    Write-Host 'Configuración de Compose válida.'
    return
}

docker info --format '{{.ServerVersion}}' | Out-Null
if ($LASTEXITCODE -ne 0) { throw 'Inicia Docker Desktop y vuelve a ejecutar el script.' }

$upArgs = @('up', '--detach', '--wait')
if ($ActualizarImagenes) { $upArgs += '--build' }

docker compose @composeArgs @upArgs
if ($LASTEXITCODE -ne 0) { throw 'El arranque falló. Revisa docker compose logs desde backend/.' }

docker compose @composeArgs ps
if ($LASTEXITCODE -ne 0) { throw 'No se pudo consultar el estado de los contenedores.' }
