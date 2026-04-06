@echo off
REM task-service 测试执行脚本

echo ========================================
echo 开始运行 task-service 单元测试
echo ========================================
echo.

REM 运行所有单元测试
echo [1/4] 运行 ElasticsearchServiceImplTest...
call mvn test -pl task-service -Dtest=ElasticsearchServiceImplTest

echo.
echo [2/4] 运行 TaskServiceImplTest...
call mvn test -pl task-service -Dtest=TaskServiceImplTest

echo.
echo [3/4] 运行 TaskControllerTest...
call mvn test -pl task-service -Dtest=TaskControllerTest

echo.
echo [4/4] 运行 VectorizeConsumerTest...
call mvn test -pl task-service -Dtest=VectorizeConsumerTest

echo.
echo ========================================
echo 单元测试执行完成
echo ========================================
echo.

REM 询问是否运行集成测试
set /p RUN_INTEGRATION="是否运行集成测试（需要 Docker）？(y/n): "
if /i "%RUN_INTEGRATION%"=="y" (
    echo.
    echo ========================================
    echo 开始运行集成测试
    echo ========================================
    echo.
    
    echo [1/3] 运行 TaskServiceIntegrationTest...
    call mvn test -pl task-service -Dtest=TaskServiceIntegrationTest
    
    echo.
    echo [2/3] 运行 ElasticsearchServiceIntegrationTest...
    call mvn test -pl task-service -Dtest=ElasticsearchServiceIntegrationTest
    
    echo.
    echo [3/3] 运行 VectorizeConsumerKafkaIntegrationTest...
    call mvn test -pl task-service -Dtest=VectorizeConsumerKafkaIntegrationTest
    
    echo.
    echo ========================================
    echo 集成测试执行完成
    echo ========================================
)

echo.
echo 生成测试报告...
call mvn surefire-report:report -pl task-service

echo.
echo ========================================
echo 测试执行全部完成
echo 测试报告位置: task-service\target\site\surefire-report.html
echo ========================================
pause
