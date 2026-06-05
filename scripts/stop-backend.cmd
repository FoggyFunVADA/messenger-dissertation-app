@echo off
REM Stop Spring Boot backend — frees SERVER_PORT from .env (default 8080)
set "PORT=8080"
if exist "%~dp0..\.env" (
    for /f "usebackq tokens=1,* delims==" %%a in ("%~dp0..\.env") do (
        if /i "%%a"=="SERVER_PORT" set "PORT=%%b"
    )
)

echo Stopping backend on port %PORT%...

powershell -NoProfile -Command ^
  "$port=%PORT%;" ^
  "Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |" ^
  "ForEach-Object { Write-Host ('Killing PID ' + $_.OwningProcess); Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue }"

powershell -NoProfile -Command ^
  "Get-CimInstance Win32_Process -Filter \"Name='java.exe'\" |" ^
  "Where-Object { $_.CommandLine -like '*messenger-backend*' -or $_.CommandLine -like '*MessengerApplication*' } |" ^
  "ForEach-Object { Write-Host ('Killing Java PID ' + $_.ProcessId); Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }"

timeout /t 2 /nobreak >nul
echo Done.
