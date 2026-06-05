@REM Maven Wrapper - run without global Maven install
@REM Usage: mvnw.cmd spring-boot:run
@echo off
setlocal

set "MAVEN_PROJECTBASEDIR=%~dp0"
cd /d "%MAVEN_PROJECTBASEDIR%"

set "WRAPPER_JAR=%MAVEN_PROJECTBASEDIR%..\.mvn\wrapper\maven-wrapper.jar"
set "WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain"

if not exist "%WRAPPER_JAR%" (
    echo Downloading Maven Wrapper...
    if not exist "%MAVEN_PROJECTBASEDIR%..\.mvn\wrapper" mkdir "%MAVEN_PROJECTBASEDIR%..\.mvn\wrapper"
    powershell -NoProfile -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri 'https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar' -OutFile '%WRAPPER_JAR%'"
)

where java >nul 2>&1
if errorlevel 1 (
    echo Java not found. Run scripts\setup-tools.cmd first.
    exit /b 1
)

java -classpath "%WRAPPER_JAR%" "-Dmaven.multiModuleProjectDirectory=%MAVEN_PROJECTBASEDIR%.." %WRAPPER_LAUNCHER% %*
exit /b %ERRORLEVEL%
