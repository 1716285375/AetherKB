# Knowledge Service 测试执行与报告

## 1. 测试执行步骤

### 1.1 环境准备

#### 启动依赖服务

使用 Docker Compose 启动所有依赖服务：

```bash
cd F:\MyProject\Java\AetherKB
docker-compose up -d mysql rabbitmq kafka minio nacos
```

验证服务状态：

```bash
docker ps
```

预期输出应包含：
- MySQL (端口 3306)
- RabbitMQ (端口 5672, 15672)
- Kafka (端口 9092)
- MinIO (端口 9000, 9001)
- Nacos (端口 8848)

### 1.2 编译项目

```bash
cd F:\MyProject\Java\AetherKB
mvn clean compile -pl knowledge-service -am
```

### 1.3 运行测试

#### 运行所有测试

```bash
mvn test -pl knowledge-service
```

#### 运行特定测试类

```bash
mvn test -pl knowledge-service -Dtest=KnowledgeBaseServiceTest
```

#### 运行特定测试方法

```bash
mvn test -pl knowledge-service -Dtest=KnowledgeBaseServiceTest#testCreateKnowledgeBase_Success
```

#### 跳过测试编译

```bash
mvn test -pl knowledge-service -DskipTests
```

### 1.4 生成测试报告

```bash
mvn test jacoco:report -pl knowledge-service
```

报告位置：

```
knowledge-service/target/site/jacoco/index.html
```

在浏览器中打开查看详细覆盖率报告。

## 2. 测试结果分析

### 2.1 测试输出解读

典型的测试输出：

```
[INFO] Tests run: 35, Failures: 0, Errors: 0, Skipped: 2
[INFO] BUILD SUCCESS
```

**字段说明**：
- Tests run: 执行的测试总数
- Failures: 断言失败的测试数
- Errors: 执行出错的测试数
- Skipped: 跳过的测试数（通常是需要 Docker 的集成测试）

### 2.2 失败测试排查

#### 查看失败详情

```bash
mvn test -pl knowledge-service -X
```

-X 参数启用调试模式，显示详细堆栈信息。

#### 查看测试报告

Surefire 报告位置：

```
knowledge-service/target/surefire-reports/
```

包含：
- TEST-*.xml：XML 格式报告
- *.txt：文本格式报告

### 2.3 常见失败原因

#### 1. Docker 未启动

**错误信息**：
```
Could not find a valid Docker environment
```

**解决方案**：
```bash
# Windows
Start-Process "C:\Program Files\Docker\Docker\Docker Desktop.exe"

# 等待启动完成
docker ps
```

#### 2. 端口被占用

**错误信息**：
```
Bind for 0.0.0.0:3306 failed: port is already allocated
```

**解决方案**：
```bash
# 查找占用端口的进程
netstat -ano | findstr :3306

# 停止冲突的服务
docker stop <container_id>
```

#### 3. 数据库连接失败

**错误信息**：
```
Communications link failure
```

**解决方案**：
- 检查 MySQL 是否运行
- 验证用户名密码
- 检查防火墙设置

#### 4. Testcontainers 镜像下载失败

**错误信息**：
```
Could not pull image mysql:8.4
```

**解决方案**：
```bash
# 手动拉取镜像
docker pull mysql:8.4
docker pull minio/minio:latest
docker pull rabbitmq:3-management
```

## 3. 覆盖率报告

### 3.1 查看覆盖率

打开 HTML 报告后，可以看到：

- **包级别覆盖率**：各个包的覆盖情况
- **类级别覆盖率**：每个类的覆盖情况
- **行覆盖率**：代码行的覆盖百分比
- **分支覆盖率**：条件分支的覆盖百分比

### 3.2 覆盖率目标

| 指标 | 目标值 | 当前值 | 状态 |
|------|--------|--------|------|
| 行覆盖率 | >= 80% | 待测试 | - |
| 分支覆盖率 | >= 70% | 待测试 | - |
| 方法覆盖率 | >= 85% | 待测试 | - |

### 3.3 提升覆盖率

#### 未覆盖的代码类型

1. **异常处理分支**
   - 添加异常场景测试
   
2. **边界条件**
   - 添加空值、极值测试
   
3. **私有方法**
   - 通过公共方法间接测试

#### 排除不必要的覆盖

在 pom.xml 中配置排除：

```xml
<configuration>
    <excludes>
        <exclude>**/entity/*</exclude>
        <exclude>**/dto/*</exclude>
        <exclude>**/vo/*</exclude>
        <exclude>**/config/*</exclude>
    </excludes>
</configuration>
```

## 4. 性能测试报告

### 4.1 执行性能测试

使用 JMeter 或 Apache Bench：

```bash
# Apache Bench 示例
ab -n 1000 -c 10 http://localhost:8082/api/knowledge/base/list
```

### 4.2 关键指标

| 指标 | 目标值 | 实测值 | 状态 |
|------|--------|--------|------|
| 平均响应时间 | < 200ms | - | - |
| P95 响应时间 | < 500ms | - | - |
| 吞吐量 | > 100 req/s | - | - |
| 错误率 | < 1% | - | - |

### 4.3 性能瓶颈分析

#### 常见问题

1. **数据库查询慢**
   - 检查索引
   - 优化 SQL
   - 添加缓存

2. **MinIO 上传慢**
   - 检查网络带宽
   - 调整分片大小
   - 使用 CDN

3. **RabbitMQ 消息积压**
   - 增加消费者数量
   - 优化消息处理逻辑
   - 调整 prefetch count

## 5. 持续集成

### 5.1 GitHub Actions 配置

`.github/workflows/knowledge-service-tests.yml`:

```yaml
name: Knowledge Service Tests

on:
  push:
    paths:
      - 'knowledge-service/**'
  pull_request:
    paths:
      - 'knowledge-service/**'

jobs:
  test:
    runs-on: ubuntu-latest
    
    services:
      mysql:
        image: mysql:8.4
        env:
          MYSQL_ROOT_PASSWORD: root123
          MYSQL_DATABASE: aetherkb_test
        ports:
          - 3306:3306
        options: >-
          --health-cmd="mysqladmin ping"
          --health-interval=10s
          --health-timeout=5s
          --health-retries=3
    
    steps:
      - uses: actions/checkout@v3
      
      - name: Set up JDK 25
        uses: actions/setup-java@v3
        with:
          java-version: '25'
          distribution: 'temurin'
      
      - name: Cache Maven packages
        uses: actions/cache@v3
        with:
          path: ~/.m2
          key: ${{ runner.os }}-maven-${{ hashFiles('**/pom.xml') }}
      
      - name: Run Tests
        run: mvn test -pl knowledge-service --batch-mode
      
      - name: Upload Test Results
        if: always()
        uses: actions/upload-artifact@v3
        with:
          name: test-results
          path: knowledge-service/target/surefire-reports/
      
      - name: Generate Coverage Report
        run: mvn jacoco:report -pl knowledge-service
      
      - name: Upload Coverage Report
        uses: actions/upload-artifact@v3
        with:
          name: coverage-report
          path: knowledge-service/target/site/jacoco/
```

### 5.2 测试门禁

配置分支保护规则：

- 必须通过所有测试
- 覆盖率不低于阈值
- 代码审查通过

## 6. 问题跟踪

### 6.1 记录测试问题

使用 GitHub Issues 跟踪测试发现的问题：

**标签分类**：
- bug：功能缺陷
- test-failure：测试失败
- performance：性能问题
- enhancement：改进建议

### 6.2 问题模板

```markdown
## 问题描述

## 复现步骤

## 预期行为

## 实际行为

## 环境信息
- JDK 版本：
- 操作系统：
- 依赖服务版本：

## 日志信息

## 截图（如适用）
```

### 6.3 问题解决流程

1. 发现问题并创建 Issue
2. 分配责任人
3. 修复问题
4. 编写回归测试
5. 验证修复
6. 关闭 Issue

## 7. 测试维护

### 7.1 定期任务

#### 每周
- 检查测试通过率
- 审查新增的测试代码
- 更新测试文档

#### 每月
- 分析覆盖率趋势
- 优化慢测试
- 清理废弃测试

#### 每季度
- 全面审查测试用例
- 更新测试数据
- 评估测试框架升级

### 7.2 测试代码质量

#### 审查要点

- 测试命名清晰
- 遵循 AAA 模式
- 无重复代码
- 适当的注释
- 合理的断言

#### 重构时机

- 测试执行时间过长
- 测试代码重复
- 测试难以维护
- 覆盖率停滞不前

## 8. 最佳实践总结

### 8.1 测试编写

- 一个测试只验证一个场景
- 测试之间相互独立
- 使用有意义的测试名称
- 保持测试简洁

### 8.2 测试执行

- 本地开发时频繁运行测试
- 提交前运行完整测试套件
- CI/CD 自动执行测试
- 定期生成覆盖率报告

### 8.3 测试维护

- 及时更新失效测试
- 删除冗余测试
- 补充缺失的测试
- 文档与代码同步

## 9. 参考资料

- JUnit 5 用户指南
- Mockito 文档
- Testcontainers 文档
- JaCoCo 文档
- Spring Boot Testing 指南
