$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

$dockerBin = "C:\Program Files\Docker\Docker\resources\bin"
if (Test-Path $dockerBin) {
    $env:Path = "$dockerBin;" + $env:Path
}

function Test-DockerEngine {
    docker info *> $null
    return $LASTEXITCODE -eq 0
}

if (-not (Test-DockerEngine)) {
    $desktop = "C:\Program Files\Docker\Docker\Docker Desktop.exe"
    if (-not (Test-Path $desktop)) {
        throw "Docker Desktop no esta instalado."
    }
    Start-Process $desktop
    Write-Host "Esperando al motor de Docker..."
    $deadline = (Get-Date).AddMinutes(4)
    do {
        Start-Sleep -Seconds 3
    } while (-not (Test-DockerEngine) -and (Get-Date) -lt $deadline)
}

if (-not (Test-DockerEngine)) {
    throw "Docker no arranco. Si WSL acaba de instalarse, reinicia Windows, acepta el acuerdo de Docker Desktop si aparece, y vuelve a correr este script."
}

docker compose up -d --wait
if ($LASTEXITCODE -ne 0) {
    throw "MongoDB o Redis no quedaron listos."
}

Write-Host "MongoDB en localhost:27017 y Redis en localhost:6379."
Write-Host "Motor:  cd workflow-engine; .\mvnw.cmd spring-boot:run"
Write-Host "Pantalla de prueba: cd demo/mfe; npm run dev"
