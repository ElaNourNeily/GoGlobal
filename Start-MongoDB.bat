@echo off
setlocal
title SkillForge - MongoDB
set "MONGO_EXE=%~dp0mongodb-server\mongodb-win32-x86_64-windows-8.0.40\bin\mongod.exe"
set "MONGO_DATA=%~dp0data\mongo-ms6"
if not exist "%MONGO_EXE%" (
    echo Install MongoDB Community Server or start your existing local MongoDB service.
    pause
    exit /b 1
)
powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 27017 -State Listen -ErrorAction SilentlyContinue) { exit 0 } else { exit 1 }"
if not errorlevel 1 (
    echo MongoDB is already listening on port 27017.
    exit /b 0
)
if not exist "%MONGO_DATA%" mkdir "%MONGO_DATA%"
echo Starting local MongoDB. Keep this window open.
"%MONGO_EXE%" --bind_ip 127.0.0.1 --port 27017 --dbpath "%MONGO_DATA%" --replSet skillforge-rs --logpath "%MONGO_DATA%\mongod.log" --logappend
if errorlevel 1 pause
endlocal
