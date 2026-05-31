@echo off
set JAVA_HOME=C:\Program Files\Java\jdk-25.0.2
cd /d "%~dp0"

echo ========================================
echo    eCom - Auction Client
echo ========================================
echo.
echo Select run mode:
echo [1] Run with Maven JavaFX Plugin (Development Mode)
echo [2] Build and Run with Fat JAR (Production Mode)
echo.
set /p choice="Enter choice (1-2, default is 1): "

if "%choice%"=="2" (
    echo.
    echo Building project and packaging Fat JAR...
    call mvnw.cmd clean package -DskipTests -q
    if %ERRORLEVEL% neq 0 (
        echo BUILD FAILED!
        pause
        exit /b 1
    )
    echo Build successful!
    echo.
    echo Starting Client from Fat JAR...
    java --add-opens javafx.graphics/com.sun.javafx.application=ALL-UNNAMED ^
         --add-opens javafx.controls/com.sun.javafx.scene.control=ALL-UNNAMED ^
         --add-opens javafx.fxml/com.sun.javafx.fxml=ALL-UNNAMED ^
         --add-exports javafx.graphics/com.sun.javafx.application=ALL-UNNAMED ^
         --add-exports javafx.controls/com.sun.javafx.scene.control=ALL-UNNAMED ^
         --add-exports javafx.fxml/com.sun.javafx.fxml=ALL-UNNAMED ^
         --add-exports javafx.base/com.sun.javafx.event=ALL-UNNAMED ^
         -jar target\eCom-1.0-SNAPSHOT-shaded.jar
) else (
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
    call mvnw.cmd javafx:run -q
)

pause