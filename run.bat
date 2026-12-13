@echo off
chcp 65001 >nul
cd /d "%~dp0"

if not exist "run.bat" (
    echo [ERROR] run.bat not found in %cd%
    pause
    exit /b 1
)

echo Starting StegoBmpApp via Gradle...
call run.bat run

if errorlevel 1 (
    echo.
    echo [ERROR] Application exited with code %errorlevel%.
)

pause