# conversation-service 开发文档索引

本文档是 conversation-service（会话管理服务）的开发文档索引，提供了完整的开发指南和技术参考。

## 文档导航

### 1. 模块概述

**文档：** [conversation-service模块概述.md](./conversation-service模块概述.md)

**内容：**
- 模块定位与职责边界
- 设计目标与演进路线
- 技术特性与核心价值
- 快速开始指南

**适用场景：** 了解模块整体情况、快速上手

---

### 2. 技术栈与依赖

**文档：** [conversation-service技术栈与依赖.md](./conversation-service技术栈与依赖.md)

**内容：**
- 核心技术栈介绍
- Maven 依赖配置详解
- 版本兼容性说明
- 开发工具推荐
- 环境要求与配置

**适用场景：** 搭建开发环境、解决依赖冲突

---

### 3. 架构设计

**文档：** [conversation-service架构设计.md](./conversation-service架构设计.md)

**内容：**
- 整体架构图与系统上下文
- 模块目录结构与分层职责
- 核心组件设计
- 数据流设计与时序图
- 数据库设计与索引策略
- 缓存设计与一致性保障
- 安全设计与异常处理
- 扩展性与监控设计

**适用场景：** 理解系统架构、进行架构评审

---

### 4. 核心功能实现

**文档：** [conversation-service核心功能实现.md](./conversation-service核心功能实现.md)

**内容：**
- 数据库表设计与建表 SQL
- 实体类、DTO、VO 完整代码
- Mapper 接口与自定义 SQL
- Service 接口与实现类
- Controller REST API 实现
- 配置类与启动类
- 关键实现要点说明

**适用场景：** 实际编码开发、代码参考

---

### 5. 配置与集成

**文档：** [conversation-service配置与集成.md](./conversation-service配置与集成.md)

**内容：**
- application.yml 完整配置
- 多环境配置管理
- API Gateway 路由配置
- 与 chat-service 的 Feign 集成
- Docker 容器化配置
- Kubernetes 部署配置
- Nacos 配置中心集成
- 健康检查与监控配置
- 日志与安全配置
- 性能调优建议

**适用场景：** 服务配置、系统集成、部署上线

---

### 6. 测试指南

**文档：** [conversation-service测试指南.md](./conversation-service测试指南.md)

**内容：**
- 测试策略与覆盖率目标
- 测试环境准备
- 单元测试示例（Service 层）
- 集成测试示例（Testcontainers）
- Controller 测试示例
- 端到端测试示例
- 性能测试示例
- 测试运行与报告
- 测试最佳实践
- 常见问题解决

**适用场景：** 编写测试用例、保证代码质量

---

### 7. 开发坑点与最佳实践

**文档：** [conversation-service开发坑点与最佳实践.md](./conversation-service开发坑点与最佳实践.md)

**内容：**
- 8 大常见开发坑点及解决方案
- 代码组织与分层规范
- 异常处理与日志规范
- 性能优化技巧
- 安全实践指南
- 测试实践建议
- 部署实践要点
- Code Review 检查清单
- 常见问题 FAQ
- 性能调优与监控告警

**适用场景：** 避免踩坑、提升代码质量

---

## 快速导航

### 新手入门路径

1. 阅读 [模块概述](./conversation-service模块概述.md) 了解整体
2. 查看 [技术栈与依赖](./conversation-service技术栈与依赖.md) 搭建环境
3. 参考 [核心功能实现](./conversation-service核心功能实现.md) 开始编码
4. 遵循 [开发坑点与最佳实践](./conversation-service开发坑点与最佳实践.md) 避免错误
5. 按照 [测试指南](./conversation-service测试指南.md) 编写测试

### 开发流程

1. **需求分析** -> 模块概述
2. **技术方案** -> 架构设计
3. **编码实现** -> 核心功能实现
4. **配置集成** -> 配置与集成
5. **测试验证** -> 测试指南
6. **代码审查** -> 开发坑点与最佳实践
7. **部署上线** -> 配置与集成（Docker/K8s）

### 问题排查

- **环境问题** -> 技术栈与依赖
- **架构疑问** -> 架构设计
- **代码问题** -> 核心功能实现 + 开发坑点与最佳实践
- **配置问题** -> 配置与集成
- **测试问题** -> 测试指南
- **性能问题** -> 开发坑点与最佳实践（性能调优章节）

---

## 与其他模块的关系

### 上游依赖

- **common 模块**：提供统一的 Result、异常处理、工具类
- **MySQL**：数据持久化
- **Redis**：上下文缓存
- **Nacos**：服务注册与发现

### 下游服务

- **chat-service**：调用 conversation-service 获取上下文和保存消息
- **api-gateway**：路由转发到 conversation-service

### 集成文档

- chat-service 集成：[配置与集成文档 - 第 3 节](./conversation-service配置与集成.md#3-与-chat-service-集成)
- Gateway 配置：[配置与集成文档 - 第 2 节](./conversation-service配置与集成.md#2-api-gateway-路由配置)

---

## 版本历史

| 版本 | 日期 | 说明 |
|------|------|------|
| 1.0.0 | 2026-04-07 | 初始版本，完成文档拆分与优化，适配 JDK 21 + Spring Boot 4.0.5 |

---

## 贡献指南

如需改进文档，请：

1. 确保符合 [CLAUDE.md](../../CLAUDE.md) 规范
2. 保持文档结构清晰
3. 提供完整的代码示例
4. 更新相关章节的交叉引用
5. 提交 PR 并说明修改原因

---

## 联系方式

- 项目仓库：[AetherKB GitHub](https://github.com/your-org/aetherkb)
- 问题反馈：GitHub Issues
- 技术讨论：项目 Discussion
