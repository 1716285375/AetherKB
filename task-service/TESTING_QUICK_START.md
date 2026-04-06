# task-service 测试快速指南

## 🚀 快速开始

### 运行所有单元测试
```bash
mvn test -pl task-service
```

### 运行单个测试类
```bash
mvn test -pl task-service -Dtest=ElasticsearchServiceImplTest
```

### 生成测试报告
```bash
mvn surefire-report:report -pl task-service
```

## 📁 测试文件位置

```
task-service/src/test/
├── java/com/aetherkb/task/
│   ├── TaskServiceIntegrationTest.java          # 集成测试
│   ├── controller/
│   │   └── TaskControllerTest.java              # Controller测试
│   ├── consumer/
│   │   ├── VectorizeConsumerTest.java           # Consumer单元测试
│   │   └── VectorizeConsumerKafkaIntegrationTest.java  # Kafka集成测试
│   └── service/impl/
│       ├── ElasticsearchServiceImplTest.java    # ES服务单元测试
│       ├── ElasticsearchServiceIntegrationTest.java      # ES集成测试
│       └── TaskServiceImplTest.java             # Task服务单元测试
├── resources/
│   └── application-test.yml                     # 测试配置
└── README.md                                    # 测试说明
```

## 🧪 测试类型

### 单元测试（无需 Docker）
- ✅ ElasticsearchServiceImplTest (9个测试)
- ✅ TaskServiceImplTest (7个测试)
- ✅ TaskControllerTest (4个测试)
- ✅ VectorizeConsumerTest (5个测试)

**总计：25个单元测试**

### 集成测试（需要 Docker）
- ⚠️ TaskServiceIntegrationTest (4个测试) - 使用 H2
- ⚠️ ElasticsearchServiceIntegrationTest (6个测试) - 使用 Testcontainers
- ⚠️ VectorizeConsumerKafkaIntegrationTest (3个测试) - 使用 Testcontainers

**总计：13个集成测试**

## 🔧 常见问题

### Q1: 如何跳过集成测试？
```bash
mvn test -pl task-service -Dtest='*Test' -DexcludedGroups=integration
```

### Q2: 如何只运行单元测试？
```bash
mvn test -pl task-service -Dtest='!*IntegrationTest'
```

### Q3: Testcontainers 启动失败？
1. 确保 Docker Desktop 正在运行
2. 检查磁盘空间（至少2-3GB）
3. Windows 用户检查 WSL 2

### Q4: 如何查看测试覆盖率？
```bash
mvn test jacoco:report -pl task-service
# 报告位置：task-service/target/site/jacoco/index.html
```

## 📊 测试统计

| 指标 | 数量 |
|------|------|
| 测试文件 | 7个 |
| 测试方法 | 38个 |
| 代码行数 | ~1,400行 |
| 预计执行时间 | 2-5分钟 |

## 💡 提示

1. **日常开发**：运行单元测试即可
2. **提交前**：运行所有测试确保无问题
3. **CI/CD**：配置自动运行所有测试
4. **调试测试**：在 IDE 中右键点击测试方法 → Debug

## 📖 详细文档

- [测试指南](../../docs/Test/task-service/task-service测试指南.md)
- [测试执行与报告](../../docs/Test/task-service/task-service测试执行与报告.md)
- [测试用例示例](../../docs/Test/task-service/task-service测试用例示例.md)
- [测试实现清单](./TEST_IMPLEMENTATION_SUMMARY.md)

---

**最后更新**：2026-04-05
