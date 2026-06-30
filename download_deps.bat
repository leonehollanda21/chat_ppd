@echo off
echo ============================================================
echo   MessageNet - Download de Dependencias (RabbitMQ Client)
echo ============================================================

if not exist lib mkdir lib

echo [1/3] Baixando amqp-client-5.21.0.jar...
powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/com/rabbitmq/amqp-client/5.21.0/amqp-client-5.21.0.jar' -OutFile 'lib\amqp-client-5.21.0.jar'"

echo [2/3] Baixando slf4j-api-1.7.36.jar...
powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/slf4j/slf4j-api/1.7.36/slf4j-api-1.7.36.jar' -OutFile 'lib\slf4j-api-1.7.36.jar'"

echo [3/3] Baixando slf4j-nop-1.7.36.jar...
powershell -Command "Invoke-WebRequest -Uri 'https://repo1.maven.org/maven2/org/slf4j/slf4j-nop/1.7.36/slf4j-nop-1.7.36.jar' -OutFile 'lib\slf4j-nop-1.7.36.jar'"

echo.
echo Dependencias baixadas em .\lib\
echo Agora execute: compile.bat
pause
