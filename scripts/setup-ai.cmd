@echo off
setlocal

echo [AI] Checking Ollama...
where ollama >nul 2>nul
if errorlevel 1 (
    echo [AI] Ollama not found. Installing with winget...
    winget install -e --id Ollama.Ollama
    if errorlevel 1 (
        echo [AI] Failed to install Ollama. Install it manually: https://ollama.com/download
        exit /b 1
    )
)

echo [AI] Pulling lightweight local model qwen2.5:1.5b...
ollama pull qwen2.5:1.5b
if errorlevel 1 (
    echo [AI] Failed to pull model. Make sure Ollama is running.
    exit /b 1
)

echo.
echo [AI] Done.
echo [AI] To use it in the app, set these values in .env:
echo AI_PROVIDER=ollama
echo AI_BASE_URL=http://localhost:11434
echo AI_MODEL=qwen2.5:1.5b

endlocal
