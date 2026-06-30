@echo off
echo ============================================================
echo   MessageNet - Compilacao
echo ============================================================

set CLASSPATH=.;lib\amqp-client-5.21.0.jar;lib\slf4j-api-1.7.36.jar;lib\slf4j-nop-1.7.36.jar

echo [1/3] Compilando interfaces...
javac -cp %CLASSPATH% server\IMessageServer.java server\IClientNode.java
if errorlevel 1 goto ERRO

echo [2/3] Compilando servidor...
javac -cp %CLASSPATH% server\MessageServer.java server\ServerMain.java
if errorlevel 1 goto ERRO

echo [3/3] Compilando cliente...
javac -cp %CLASSPATH% client\ChatNetworkClient.java client\ChatApp.java client\LoginWindow.java client\Main.java
if errorlevel 1 goto ERRO

echo.
echo ============================================================
echo   Compilacao concluida com sucesso!
echo   Proximos passos:
echo     1. docker start rabbitmq
echo     2. run_server.bat
echo     3. run_client.bat  (abra em multiplos terminais)
echo ============================================================
goto FIM

:ERRO
echo.
echo ERRO na compilacao! Verifique:
echo   - Java JDK instalado (java -version)
echo   - JARs em .\lib\ (execute download_deps.bat)
pause
exit /b 1

:FIM
pause
