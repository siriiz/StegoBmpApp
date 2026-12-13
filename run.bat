@echo off
chcp 65001 >nul
cd /d "%~dp0"

if not exist "build\libs\StegoBmpApp-1.0-all.jar" (
    echo JAR not found, building fatJar...
    call gradlew.bat fatJar
    if errorlevel 1 (
        echo [ERROR] Build failed.
        pause
        exit /b 1
    )
)

java -Dfile.encoding=UTF-8 -jar "build\libs\StegoBmpApp-1.0-all.jar"

if errorlevel 1 (
    echo.
    echo [ERROR] Application exited with code %errorlevel%.
)

pause