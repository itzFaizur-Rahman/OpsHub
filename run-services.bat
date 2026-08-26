@echo off
echo ===================================================
echo  OpsHub Microservices Starter
echo ===================================================

echo Building all services with Maven...
call "C:\apache-maven-3.9.16-bin\apache-maven-3.9.16\bin\mvn.cmd" clean package -DskipTests
if %ERRORLEVEL% NEQ 0 (
    echo Build failed!
    exit /b %ERRORLEVEL%
)

echo.
echo Starting User Service (Port 8081)...
start "User Service (:8081)" java -jar "%~dp0user-service\target\user-service-1.0.0.jar"

echo Starting Task Service (Port 8082)...
start "Task Service (:8082)" java -jar "%~dp0task-service\target\task-service-1.0.0.jar"

echo Starting Monitoring Service (Port 8083)...
start "Monitoring Service (:8083)" java -jar "%~dp0monitoring-service\target\monitoring-service-1.0.0.jar"

echo.
echo ===================================================
echo All 3 OpsHub services are starting!
echo User Service:       http://localhost:8081
echo Task Service:       http://localhost:8082
echo Monitoring Service: http://localhost:8083
echo Live Dashboard:     http://localhost:8083/dashboard
echo ===================================================
