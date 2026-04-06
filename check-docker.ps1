# 检查 Docker 环境
Write-Host "=== 检查 Docker 状态 ===" -ForegroundColor Cyan

# 1. 检查 Docker 是否运行
Write-Host "`n1. 检查 Docker 版本..." -ForegroundColor Yellow
try {
    $dockerVersion = docker version --format "{{.Server.Version}}" 2>&1
    if ($LASTEXITCODE -eq 0) {
        Write-Host "   ✓ Docker 正在运行 (版本: $dockerVersion)" -ForegroundColor Green
    } else {
        Write-Host "   ✗ Docker 未运行或无法访问" -ForegroundColor Red
        exit 1
    }
} catch {
    Write-Host "   ✗ Docker 命令执行失败" -ForegroundColor Red
    exit 1
}

# 2. 检查命名管道
Write-Host "`n2. 检查 Docker 命名管道..." -ForegroundColor Yellow
if (Test-Path \\.\pipe\docker_engine) {
    Write-Host "   ✓ 命名管道存在" -ForegroundColor Green
} else {
    Write-Host "   ✗ 命名管道不存在" -ForegroundColor Red
}

# 3. 检查 Ryuk 容器
Write-Host "`n3. 检查 Testcontainers Ryuk..." -ForegroundColor Yellow
$ryuk = docker ps --filter "name=ryuk" --format "{{.Names}}" 2>&1
if ($ryuk) {
    Write-Host "   ✓ Ryuk 容器正在运行: $ryuk" -ForegroundColor Green
} else {
    Write-Host "   ℹ Ryuk 容器未运行（会在首次测试时自动创建）" -ForegroundColor Yellow
}

# 4. 测试 Docker 连接
Write-Host "`n4. 测试 Docker 连接..." -ForegroundColor Yellow
try {
    docker info | Out-Null
    if ($LASTEXITCODE -eq 0) {
        Write-Host "   ✓ Docker 连接正常" -ForegroundColor Green
    }
} catch {
    Write-Host "   ✗ Docker 连接失败" -ForegroundColor Red
}

Write-Host "`n=== 检查完成 ===" -ForegroundColor Cyan
