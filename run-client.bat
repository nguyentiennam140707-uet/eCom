@echo off
set JAVA_HOME=C:\Program Files\Java\jdk-25.0.2
cd /d "%~dp0"

echo ========================================
echo    eCom - Auction Client
echo ========================================
echo.

if not exist "eCom-1.0-SNAPSHOT-shaded.jar" (
    echo Fat JAR not found. Building...
    call mvnw.cmd clean package -DskipTests -q
    if %ERRORLEVEL% neq 0 (
        echo BUILD FAILED!
        pause
        exit /b 1
    )
    echo Build successful!
    echo.
)

echo Starting Client...
echo.

java --add-opens javafx.graphics/com.sun.javafx.application=ALL-UNNAMED ^
     --add-opens javafx.controls/com.sun.javafx.scene.control=ALL-UNNAMED ^
     --add-opens javafx.fxml/com.sun.javafx.fxml=ALL-UNNAMED ^
     --add-exports javafx.graphics/com.sun.javafx.application=ALL-UNNAMED ^
     --add-exports javafx.controls/com.sun.javafx.scene.control=ALL-UNNAMED ^
     --add-exports javafx.fxml/com.sun.javafx.fxml=ALL-UNNAMED ^
     --add-exports javafx.base/com.sun.javafx.event=ALL-UNNAMED ^
     -jar eCom-1.0-SNAPSHOT-shaded.jar

pause