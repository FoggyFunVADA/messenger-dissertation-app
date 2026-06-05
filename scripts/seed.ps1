param(
    [int]$Users = 10,
    [int]$Chats = 50,
    [int]$MessagesPerChat = 100
)

$ErrorActionPreference = "Stop"
$ProjectRoot = Split-Path -Parent $PSScriptRoot

$token = $env:SEED_TOKEN
if (-not $token) {
    Write-Host "Login required. Provide SEED_TOKEN env var or login first." -ForegroundColor Yellow
    Write-Host "Example:" -ForegroundColor Gray
    Write-Host '  $body = @{ username = "admin"; password = "admin123" } | ConvertTo-Json'
    Write-Host '  $r = Invoke-RestMethod -Uri "http://localhost:8080/api/auth/login" -Method POST -Body $body -ContentType "application/json"'
    Write-Host '  $env:SEED_TOKEN = $r.token'
    Write-Host "  .\scripts\seed.ps1 -Users 10 -Chats 50 -MessagesPerChat 1000"
    exit 1
}

$url = "http://localhost:8080/api/benchmarks/seed?users=$Users&chats=$Chats&messagesPerChat=$MessagesPerChat"
Write-Host "Seeding dataset: users=$Users, chats=$Chats, messagesPerChat=$MessagesPerChat" -ForegroundColor Cyan

$headers = @{ Authorization = "Bearer $token" }
$result = Invoke-RestMethod -Uri $url -Method POST -Headers $headers

Write-Host "Seed complete:" -ForegroundColor Green
$result | ConvertTo-Json -Depth 5
