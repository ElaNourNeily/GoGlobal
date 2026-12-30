@echo off
setlocal
title SkillForge - Keycloak
set "JAVA_HOME=%USERPROFILE%\.jdks\ms-21.0.10"
set "PATH=%JAVA_HOME%\bin;%PATH%"
cd /d "%~dp0keycloak-26.8.2"
if not exist "bin\kc.bat" (
    echo Keycloak installation not found.
    pause
    exit /b 1
)
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo Java 21 not found. Check JAVA_HOME in this launcher.
    pause
    exit /b 1
)
if not exist "data\h2\keycloakdb.mv.db" (
    echo Existing Keycloak database not found. Startup cancelled to protect your realm.
    pause
    exit /b 1
)
if /i "%~1"=="--check" (
    echo Keycloak launcher configuration OK.
    exit /b 0
)
echo Starting Keycloak at http://localhost:8080
echo Keep this window open while using SkillForge.
call bin\kc.bat start-dev --db=dev-file --http-host=127.0.0.1 --http-port=8080
if errorlevel 1 pause
endlocal