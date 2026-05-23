@echo off
set JAVA_HOME=C:\Program Files\Java\jdk-25.0.2
cd /d D:\GitHub\eCom

echo Starting eCom Server...
echo.

call mvnw.cmd -pl server exec:java -Dexec.mainClass="com.build.ecom.server.ServerApp"

pause