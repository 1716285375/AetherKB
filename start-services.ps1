# AetherKB Local Development Environment Startup Script
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  AetherKB Local Service Startup" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

$projectRoot = "F:\MyProject\Java\AetherKB"

# Set JDK 21 environment variables
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:PATH = "$env:JAVA_HOME\bin;$env:PATH"

Write-Host "[OK] JDK 21 configured: $env:JAVA_HOME" -ForegroundColor Green
Write-Host "[OK] Java version: $(java -version 2>&1 | Select-String 'version' | ForEach-Object { $_.Line })" -ForegroundColor Green
Write-Host ""

# 1. Initialize database
Write-Host "[1/7] Initializing database..." -ForegroundColor Yellow
try {
    Get-Content "$projectRoot\conversation-service\src\main\resources\db\schema.sql" | docker exec -i aetherkb-mysql mysql -uroot -proot123 aetherkb
    Write-Host "[OK] Database initialized successfully" -ForegroundColor Green
} catch {
    Write-Host "[ERROR] Database initialization failed: $_" -ForegroundColor Red
    exit 1
}

# 2. Wait for Nacos to be ready
Write-Host "`n[2/7] Waiting for Nacos to be ready..." -ForegroundColor Yellow
$maxRetries = 30
$retryCount = 0
while ($retryCount -lt $maxRetries) {
    try {
        $healthStatus = docker inspect aetherkb-nacos --format='{{.State.Health.Status}}' 2>$null
        if ($healthStatus -eq 'healthy') {
            Write-Host "[OK] Nacos is ready (status: healthy)" -ForegroundColor Green
            break
        } else {
            $retryCount++
            Write-Host "  Waiting for Nacos... ($retryCount/$maxRetries) [Current status: $healthStatus]" -ForegroundColor Gray
            Start-Sleep -Seconds 3
        }
    } catch {
        $retryCount++
        Write-Host "  Waiting for Nacos... ($retryCount/$maxRetries)" -ForegroundColor Gray
        Start-Sleep -Seconds 3
    }
}

if ($retryCount -ge $maxRetries) {
    Write-Host "[ERROR] Nacos startup timeout" -ForegroundColor Red
    exit 1
}

# 3. Start conversation-service
Write-Host "`n[3/7] Starting conversation-service (port 8085)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$env:JAVA_HOME='$env:JAVA_HOME'; `$env:PATH='$env:JAVA_HOME\bin;' + `$env:PATH; cd '$projectRoot\conversation-service'; mvn spring-boot:run" -WindowStyle Normal
Start-Sleep -Seconds 5

# 4. Start chat-service
Write-Host "[4/7] Starting chat-service (port 8084)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$env:JAVA_HOME='$env:JAVA_HOME'; `$env:PATH='$env:JAVA_HOME\bin;' + `$env:PATH; cd '$projectRoot\chat-service'; mvn spring-boot:run" -WindowStyle Normal
Start-Sleep -Seconds 5

# 5. Start user-service
Write-Host "[5/7] Starting user-service (port 8081)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$env:JAVA_HOME='$env:JAVA_HOME'; `$env:PATH='$env:JAVA_HOME\bin;' + `$env:PATH; cd '$projectRoot\user-service'; mvn spring-boot:run" -WindowStyle Normal
Start-Sleep -Seconds 5

# 6. Start knowledge-service
Write-Host "[6/7] Starting knowledge-service (port 8082)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$env:JAVA_HOME='$env:JAVA_HOME'; `$env:PATH='$env:JAVA_HOME\bin;' + `$env:PATH; cd '$projectRoot\knowledge-service'; mvn spring-boot:run" -WindowStyle Normal
Start-Sleep -Seconds 5

# 7. Start api-gateway
Write-Host "[7/7] Starting api-gateway (port 8080)..." -ForegroundColor Yellow
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$env:JAVA_HOME='$env:JAVA_HOME'; `$env:PATH='$env:JAVA_HOME\bin;' + `$env:PATH; cd '$projectRoot\api-gateway'; mvn spring-boot:run" -WindowStyle Normal

Write-Host "`n========================================" -ForegroundColor Green
Write-Host "  All service startup commands executed!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host ""
Write-Host "Service URLs:" -ForegroundColor Cyan
Write-Host "  - API Gateway:           http://localhost:8080" -ForegroundColor White
Write-Host "  - User Service:          http://localhost:8081" -ForegroundColor White
Write-Host "  - Knowledge Service:     http://localhost:8082" -ForegroundColor White
Write-Host "  - Chat Service:          http://localhost:8084" -ForegroundColor White
Write-Host "  - Conversation Service:  http://localhost:8085" -ForegroundColor White
Write-Host ""
Write-Host "Note: Each service runs in a separate PowerShell window" -ForegroundColor Yellow
Write-Host "      Please wait 30-60 seconds for all services to fully start" -ForegroundColor Yellow
