@echo off
REM Install Java 17, Maven, Node.js LTS via winget (Windows 10/11)
echo === Installing development tools ===
echo.

where winget >nul 2>&1
if errorlevel 1 (
    echo winget not found. Install "App Installer" from Microsoft Store, then retry.
    echo.
    echo Manual download links:
    echo   Java 17:  https://adoptium.net/temurin/releases/?version=17
    echo   Maven:    https://maven.apache.org/download.cgi
    echo   Node.js:  https://nodejs.org/
    pause
    exit /b 1
)

echo [1/3] Eclipse Temurin JDK 17...
winget install --id EclipseAdoptium.Temurin.17.JDK -e --accept-source-agreements --accept-package-agreements

echo [2/3] Apache Maven...
winget install --id Apache.Maven -e --accept-source-agreements --accept-package-agreements

echo [3/3] Node.js LTS...
winget install --id OpenJS.NodeJS.LTS -e --accept-source-agreements --accept-package-agreements

echo.
echo === Done ===
echo Close and reopen CMD/PowerShell so PATH updates.
echo Verify:
echo   java -version
echo   mvn -version
echo   node -version
echo   npm -version
echo.
echo Or use Maven Wrapper without global Maven:
echo   cd backend
echo   mvnw.cmd spring-boot:run
pause
