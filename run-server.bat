@echo off
set JAVA_HOME=C:\Program Files\Java\jdk-25.0.2
cd /d D:\GitHub\eCom

echo Starting eCom Server...
echo.

set CP=server\target\classes;common\target\classes
set CP=%CP%;%USERPROFILE%\.m2\repository\com\fasterxml\jackson\core\jackson-databind\2.17.0\jackson-databind-2.17.0.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\com\fasterxml\jackson\core\jackson-core\2.17.0\jackson-core-2.17.0.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\com\fasterxml\jackson\core\jackson-annotations\2.17.0\jackson-annotations-2.17.0.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\com\fasterxml\jackson\datatype\jackson-datatype-jsr310\2.17.0\jackson-datatype-jsr310-2.17.0.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\org\xerial\sqlite-jdbc\3.45.1.0\sqlite-jdbc-3.45.1.0.jar
set CP=%CP%;%USERPROFILE%\.m2\repository\org\slf4j\slf4j-api\1.7.36\slf4j-api-1.7.36.jar

echo Classpath: %CP%
echo.

java -cp "%CP%" com.build.ecom.server.ServerApp

pause