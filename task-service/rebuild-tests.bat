@echo off
REM 清理并重新编译测试

echo ========================================
echo 清理 Maven 缓存并重新编译
echo ========================================
echo.

echo [1/3] 清理项目...
call mvn clean -pl task-service

echo.
echo [2/3] 重新编译...
call mvn compile -pl task-service

echo.
echo [3/3] 编译测试代码...
call mvn test-compile -pl task-service

echo.
echo ========================================
echo 编译完成！现在可以运行测试了
echo ========================================
echo.
echo 运行单元测试（不包含集成测试）：
echo   mvn test -pl task-service -Dtest='!*IntegrationTest'
echo.
echo 运行所有测试：
echo   mvn test -pl task-service
echo.
pause
