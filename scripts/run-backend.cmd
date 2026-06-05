@echo off
REM Run backend with .env loaded (CMD)
cd /d "%~dp0.."

if not exist ".env" (
    echo .env not found. Run scripts\setup-env.cmd first.
    exit /b 1
)

echo Checking Docker services...
docker info >nul 2>&1
if errorlevel 1 (
    echo [ERROR] Docker is not running. Start Docker Desktop first.
    exit /b 1
)

docker compose ps 2>nul | findstr /i "running" >nul
if errorlevel 1 (
    echo Starting Docker Compose...
    docker compose up -d
    echo Waiting 30 seconds for databases...
    timeout /t 30 /nobreak >nul
)

REM Free port if previous backend instance still running
call "%~dp0stop-backend.cmd"

cd backend
echo.
echo Starting Spring Boot backend on http://localhost:8082
echo Press Ctrl+C to stop.
echo.
call mvnw.cmd spring-boot:run -DskipTests
