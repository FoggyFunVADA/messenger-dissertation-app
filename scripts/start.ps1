# Start infrastructure and optionally backend/frontend
param(
    [switch]$InfraOnly,
    [switch]$WithBackend,
    [switch]$WithFrontend
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

if (-not (Test-Path ".env")) {
    Copy-Item ".env.example" ".env"
    Write-Host "Created .env from .env.example" -ForegroundColor Yellow
} else {
    Write-Host ".env already exists" -ForegroundColor Gray
}

Write-Host "Starting Docker Compose services..." -ForegroundColor Cyan
docker compose up -d

Write-Host "Waiting for services to become healthy..." -ForegroundColor Cyan
$maxWait = 120
$elapsed = 0
while ($elapsed -lt $maxWait) {
    $healthy = docker compose ps --format json | ConvertFrom-Json
    $allHealthy = $true
    foreach ($svc in $healthy) {
        if ($svc.Health -and $svc.Health -ne "healthy") {
            $allHealthy = $false
            break
        }
    }
    if ($allHealthy) { break }
    Start-Sleep -Seconds 5
    $elapsed += 5
    Write-Host "  ... waiting ($elapsed s)" -ForegroundColor Gray
}

Write-Host "Docker services status:" -ForegroundColor Green
docker compose ps

if ($InfraOnly) {
    Write-Host "`nInfrastructure is running. Start backend and frontend manually." -ForegroundColor Green
    exit 0
}

if ($WithBackend) {
    Write-Host "`nStarting backend..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$ProjectRoot\backend'; mvn spring-boot:run"
}

if ($WithFrontend) {
    Write-Host "Starting frontend..." -ForegroundColor Cyan
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "cd '$ProjectRoot\frontend'; if (-not (Test-Path node_modules)) { npm install }; npm run dev"
}

Write-Host "`nDone. Services:" -ForegroundColor Green
Write-Host "  MongoDB:         localhost:27017"
Write-Host "  Mongo Express:   http://localhost:8081"
Write-Host "  Elasticsearch:   http://localhost:9200"
Write-Host "  Kibana:          http://localhost:5601"
Write-Host "  PostgreSQL:      localhost:5432"
Write-Host "  pgAdmin:         http://localhost:5050"
Write-Host "  Redis:           localhost:6379"
Write-Host "  Backend API:     http://localhost:8080"
Write-Host "  Frontend:        http://localhost:5173"
