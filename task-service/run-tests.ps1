# task-service 测试执行脚本 (PowerShell)

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "开始运行 task-service 单元测试" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""

# 运行所有单元测试
$tests = @(
    "ElasticsearchServiceImplTest",
    "TaskServiceImplTest",
    "TaskControllerTest",
    "VectorizeConsumerTest"
)

$index = 1
foreach ($test in $tests) {
    Write-Host "[$index/4] 运行 $test..." -ForegroundColor Yellow
    mvn test -pl task-service "-Dtest=$test"
    Write-Host ""
    $index++
}

Write-Host "========================================" -ForegroundColor Green
Write-Host "单元测试执行完成" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
Write-Host ""

# 询问是否运行集成测试
$runIntegration = Read-Host "是否运行集成测试（需要 Docker）？(y/n)"
if ($runIntegration -eq "y" -or $runIntegration -eq "Y") {
    Write-Host ""
    Write-Host "========================================" -ForegroundColor Cyan
    Write-Host "开始运行集成测试" -ForegroundColor Cyan
    Write-Host "========================================" -ForegroundColor Cyan
    Write-Host ""
    
    $integrationTests = @(
        "TaskServiceIntegrationTest",
        "ElasticsearchServiceIntegrationTest",
        "VectorizeConsumerKafkaIntegrationTest"
    )
    
    $index = 1
    foreach ($test in $integrationTests) {
        Write-Host "[$index/3] 运行 $test..." -ForegroundColor Yellow
        mvn test -pl task-service "-Dtest=$test"
        Write-Host ""
        $index++
    }
    
    Write-Host "========================================" -ForegroundColor Green
    Write-Host "集成测试执行完成" -ForegroundColor Green
    Write-Host "========================================" -ForegroundColor Green
}

Write-Host ""
Write-Host "生成测试报告..." -ForegroundColor Yellow
mvn surefire-report:report -pl task-service

Write-Host ""
Write-Host "========================================" -ForegroundColor Green
Write-Host "测试执行全部完成" -ForegroundColor Green
Write-Host "测试报告位置: task-service\target\site\surefire-report.html" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Green
