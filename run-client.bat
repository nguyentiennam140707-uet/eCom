@echo off
cd /d "%~dp0"

echo ========================================
echo    eCom - Auction Client
echo ========================================
echo.

echo Building project...
call mvnw.cmd clean compile -q
if %ERRORLEVEL% neq 0 (
    echo BUILD FAILED!
    pause
    exit /b 1
)
echo Build successful!
echo.
echo Starting Client...
echo.

call mvnw.cmd javafx:run -q

pause