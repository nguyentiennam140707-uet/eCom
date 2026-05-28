@echo off
set JAVA_HOME=C:\Program Files\Java\jdk-25.0.2
cd /d D:\GitHub\eCom

echo ========================================
echo    eCom - Auction Server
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
echo Starting Server...
echo.

call mvnw.cmd exec:java -Dexec.mainClass="com.build.ecom.server.ServerApp" -q

pause