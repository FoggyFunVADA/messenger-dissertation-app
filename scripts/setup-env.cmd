@echo off
REM Copy .env.example to .env (works in CMD and when double-clicked)
cd /d "%~dp0.."
if not exist ".env" (
    copy /Y ".env.example" ".env" >nul
    echo Created .env from .env.example
) else (
    echo .env already exists, skipped
)
