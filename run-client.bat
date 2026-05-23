@echo off
set JAVA_HOME=C:\Program Files\Java\jdk-25.0.2
cd /d D:\GitHub\eCom

echo Starting eCom Client...
echo.

call mvnw.cmd -pl client javafx:run

pause