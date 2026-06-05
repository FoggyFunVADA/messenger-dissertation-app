param(
    [switch]$NoCache
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

Write-Host "Stopping services..." -ForegroundColor Cyan
docker compose down

if ($NoCache) {
    Write-Host "Rebuilding with --no-cache..." -ForegroundColor Cyan
    docker compose build --no-cache
}

Write-Host "Starting services..." -ForegroundColor Cyan
docker compose up -d

Write-Host "Rebuilding backend..." -ForegroundColor Cyan
Set-Location "$ProjectRoot\backend"
mvn clean package -DskipTests

Write-Host "Rebuilding frontend..." -ForegroundColor Cyan
Set-Location "$ProjectRoot\frontend"
if (-not (Test-Path node_modules)) { npm install }
npm run build

Write-Host "Rebuild complete." -ForegroundColor Green
