@echo off
setlocal
title SkillForge - MS6 Assistance
cd /d "%~dp0BackEnd\ms6"
set "MS6_PHP=php"
if exist ".local-runtime\php-8.5.14\php.exe" (
    set "MS6_PHP=%CD%\.local-runtime\php-8.5.14\php.exe"
    set "PHPRC=%CD%\.local-runtime\php-8.5.14"
    set "PATH=%CD%\.local-runtime\php-8.5.14;%PATH%"
)
if /i "%~1"=="--worker" goto worker
if not exist "vendor\autoload.php" (
    echo Install Composer dependencies in BackEnd\ms6 first.
    pause
    exit /b 1
)
if not exist ".env" (
    echo Configure .env and initialize the local database first.
    pause
    exit /b 1
)
"%MS6_PHP%" -r "exit(extension_loaded('mongodb')?0:1);"
if errorlevel 1 (
    echo MongoDB PHP extension is missing. See BackEnd\ms6\README.md.
    pause
    exit /b 1
)
powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 8087 -State Listen -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }"
if not errorlevel 1 (
    echo MS6 is already running on port 8087.
    pause
    exit /b 0
)
"%MS6_PHP%" artisan ms6:mongo-status --no-ansi
if errorlevel 1 (
    if exist "%~dp0mongodb-server\mongodb-win32-x86_64-windows-8.0.40\bin\mongod.exe" start "SkillForge MongoDB" "%~dp0Start-MongoDB.bat"
    for /L %%i in (1,1,20) do (
        timeout /t 2 /nobreak >nul
        "%MS6_PHP%" artisan ms6:mongo-status --no-ansi >nul 2>&1
        if not errorlevel 1 goto mongo_ready
    )
    echo MongoDB is not ready. Start it before MS6.
    pause
    exit /b 1
)
:mongo_ready
"%MS6_PHP%" artisan ms6:mongo-setup --no-ansi
if errorlevel 1 (
    pause
    exit /b 1
)
echo Starting MS6 on port 8087. Keep both terminals open.
start "SkillForge MS6 Events" "%~f0" --worker
pushd public
"%MS6_PHP%" -S 127.0.0.1:8087 ../vendor/laravel/framework/src/Illuminate/Foundation/resources/server.php
popd
if errorlevel 1 pause
exit /b 0
:worker
"%MS6_PHP%" artisan ms6:worker --no-ansi
if errorlevel 1 pause
endlocal
