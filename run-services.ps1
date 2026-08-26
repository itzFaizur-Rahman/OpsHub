# OpsHub Monorepo Service Starter
Write-Host "=================================================" -ForegroundColor Cyan
Write-Host " OpsHub Microservices Starter" -ForegroundColor Cyan
Write-Host "=================================================" -ForegroundColor Cyan

$root = $PSScriptRoot

Write-Host "Building all services with Maven..." -ForegroundColor Yellow
& "C:\apache-maven-3.9.16-bin\apache-maven-3.9.16\bin\mvn.cmd" clean package -DskipTests
if ($LASTEXITCODE -ne 0) {
    Write-Host "Build failed!" -ForegroundColor Red
    exit 1
}

Write-Host "`nStarting User Service on port 8081..." -ForegroundColor Green
$p1 = Start-Process java -ArgumentList "-jar", "$root\user-service\target\user-service-1.0.0.jar" -PassThru

Write-Host "Starting Task Service on port 8082..." -ForegroundColor Green
$p2 = Start-Process java -ArgumentList "-jar", "$root\task-service\target\task-service-1.0.0.jar" -PassThru

Write-Host "Starting Monitoring Service on port 8083..." -ForegroundColor Green
$p3 = Start-Process java -ArgumentList "-jar", "$root\monitoring-service\target\monitoring-service-1.0.0.jar" -PassThru

Write-Host "`nAll 3 services launched in background processes!" -ForegroundColor Cyan
Write-Host "  - User Service:       http://localhost:8081"
Write-Host "  - Task Service:       http://localhost:8082"
Write-Host "  - Monitoring Service: http://localhost:8083"
Write-Host "  - Live Dashboard:     http://localhost:8083/dashboard"
Write-Host "`nProcess IDs: User($($p1.Id)), Task($($p2.Id)), Monitoring($($p3.Id))"
Write-Host "To stop them: Stop-Process -Id $($p1.Id), $($p2.Id), $($p3.Id)"
