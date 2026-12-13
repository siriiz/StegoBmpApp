@echo off
chcp 65001 >nul
cd /d "%~dp0"

set "JAR=build\libs\StegoBmpApp-1.0.jar"
set "JAVADOC_SRC=build\docs\javadoc"
set "JAVADOC_DST=docs\javadoc"

where gradle >nul 2>&1
if %errorlevel% equ 0 (
    set "GRADLE_CMD=gradle"
) else (
    if not exist "gradle\wrapper\gradle-wrapper.jar" (
        echo [ERROR] gradle-wrapper.jar not found and system gradle is not in PATH.
        pause
        exit /b 1
    )
    set "GRADLE_CMD=gradlew.bat"
)

echo Generating Javadoc...
call %GRADLE_CMD% javadoc
if errorlevel 1 (
    echo [ERROR] Javadoc generation failed.
    pause
    exit /b 1
)

if exist "%JAVADOC_SRC%" (
    echo Syncing Javadoc to %JAVADOC_DST%...
    if exist "%JAVADOC_DST%" rmdir /s /q "%JAVADOC_DST%"
    mkdir "%JAVADOC_DST%"
    xcopy /E /I /Y "%JAVADOC_SRC%\*" "%JAVADOC_DST%\" >nul
    if errorlevel 1 (
        echo [ERROR] Failed to copy Javadoc to %JAVADOC_DST%.
        pause
        exit /b 1
    )
) else (
    echo [ERROR] Source Javadoc folder %JAVADOC_SRC% was not created.
    pause
    exit /b 1
)

echo Building JAR...
call %GRADLE_CMD% jar
if errorlevel 1 (
    echo [ERROR] Build failed.
    pause
    exit /b 1
)

java -Dfile.encoding=UTF-8 -jar "%JAR%"

if errorlevel 1 (
    echo.
    echo [ERROR] Application exited with code %errorlevel%.
)

pause