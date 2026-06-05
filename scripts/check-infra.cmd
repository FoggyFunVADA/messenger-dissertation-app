@echo off
cd /d "%~dp0.."
echo === Infrastructure check ===
echo.

docker info >nul 2>&1
if errorlevel 1 (
    echo [FAIL] Docker is not running. Start Docker Desktop first.
    exit /b 1
) else (
    echo [OK]   Docker is running
)

docker compose ps --format "table {{.Name}}\t{{.Status}}" 2>nul
echo.

set "PGPORT=5433"
if exist ".env" (
    for /f "usebackq tokens=1,* delims==" %%a in (".env") do (
        if /i "%%a"=="POSTGRES_PORT" set "PGPORT=%%b"
    )
)

echo Testing MongoDB (27017)...
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient).Connect('localhost',27017); Write-Host '[OK]   MongoDB port open' } catch { Write-Host '[FAIL] MongoDB not reachable on 27017' }"

echo Testing PostgreSQL port %PGPORT%...
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient).Connect('localhost',%PGPORT%); Write-Host '[OK]   PostgreSQL port open' } catch { Write-Host '[FAIL] PostgreSQL not reachable on %PGPORT%' }"

echo Testing Elasticsearch (9200)...
powershell -NoProfile -Command "try { $r = Invoke-WebRequest -Uri 'http://localhost:9200' -TimeoutSec 3; Write-Host '[OK]   Elasticsearch responding' } catch { Write-Host '[FAIL] Elasticsearch not reachable' }"

echo Testing Redis (6379)...
powershell -NoProfile -Command "try { (New-Object Net.Sockets.TcpClient).Connect('localhost',6379); Write-Host '[OK]   Redis port open' } catch { Write-Host '[FAIL] Redis not reachable' }"

echo.
echo If PostgreSQL fails: local PG may occupy 5432. Project uses port %PGPORT%.
echo Run: docker compose down
echo      docker compose up -d
echo.
pause
