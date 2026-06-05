# Install Java 17, Maven, Node.js LTS via winget
$ErrorActionPreference = "Stop"

if (-not (Get-Command winget -ErrorAction SilentlyContinue)) {
    Write-Host "winget not found. Install App Installer from Microsoft Store." -ForegroundColor Red
    Write-Host "Manual: https://adoptium.net  https://maven.apache.org  https://nodejs.org"
    exit 1
}

Write-Host "Installing JDK 17..." -ForegroundColor Cyan
winget install --id EclipseAdoptium.Temurin.17.JDK -e --accept-source-agreements --accept-package-agreements

Write-Host "Installing Maven..." -ForegroundColor Cyan
winget install --id Apache.Maven -e --accept-source-agreements --accept-package-agreements

Write-Host "Installing Node.js LTS..." -ForegroundColor Cyan
winget install --id OpenJS.NodeJS.LTS -e --accept-source-agreements --accept-package-agreements

Write-Host "`nDone. Restart terminal and run:" -ForegroundColor Green
Write-Host "  java -version"
Write-Host "  mvn -version"
Write-Host "  node -version"
