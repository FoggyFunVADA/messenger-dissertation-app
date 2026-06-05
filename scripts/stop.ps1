$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot
Set-Location $ProjectRoot

Write-Host "Stopping Docker Compose services..." -ForegroundColor Cyan
docker compose down

Write-Host "All services stopped." -ForegroundColor Green
