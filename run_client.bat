@echo off
echo ============================================================
echo   MessageNet - Cliente (GUI Swing)
echo ============================================================
echo.

set CLASSPATH=.;lib\amqp-client-5.21.0.jar;lib\slf4j-api-1.7.36.jar;lib\slf4j-nop-1.7.36.jar

java -cp %CLASSPATH% client.Main
pause
