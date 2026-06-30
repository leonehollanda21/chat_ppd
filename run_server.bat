@echo off
echo ============================================================
echo   MessageNet - Servidor (RMI + RabbitMQ)
echo   Porta RMI: 1099
echo ============================================================
echo.
echo Certifique-se de que o RabbitMQ esta rodando:
echo   docker start rabbitmq
echo.

set CLASSPATH=.;lib\amqp-client-5.21.0.jar;lib\slf4j-api-1.7.36.jar;lib\slf4j-nop-1.7.36.jar

java -cp %CLASSPATH% server.ServerMain
pause
