# AetherKB 完整部署指南

## 概述

本文档说明如何使用 Docker Compose 部署完整的 AetherKB 系统，包括所有基础设施和应用服务。

## 系统架构

```
客户端 → API Gateway (8080)
         ├─→ chat-service (8084)
         │    ├─→ conversation-service (8085) [Feign]
         │    ├─→ Elasticsearch (9200)
         │    └─→ Redis (6379)
         └─→ conversation-service (8085)
              ├─→ MySQL (3306)
              └─→ Redis (6379)

所有服务注册到 Nacos (8848)
```

## 前置要求

### 必需软件

- **Docker**: 20.10+
- **Docker Compose**: 2.0+
- **内存**: 至少 8GB 可用
- **磁盘**: 至少 10GB 可用空间

### 验证安装

```bash
docker --version
docker-compose --version
```

## 快速启动

### 1. 构建并启动所有服务

```bash
# 在项目根目录执行
docker-compose -f docker-compose-full.yml up -d --build
```

### 2. 查看服务状态

```bash
docker-compose -f docker-compose-full.yml ps
```

预期输出：
```
NAME                             STATUS                    PORTS
aetherkb-api-gateway             Up (healthy)              0.0.0.0:8080->8080/tcp
aetherkb-chat-service            Up (healthy)              0.0.0.0:8084->8084/tcp
aetherkb-conversation-service    Up (healthy)              0.0.0.0:8085->8085/tcp
aetherkb-elasticsearch           Up (healthy)              0.0.0.0:9200->9200/tcp
aetherkb-mysql                   Up (healthy)              0.0.0.0:3306->3306/tcp
aetherkb-nacos                   Up (healthy)              0.0.0.0:8848->8848/tcp
aetherkb-redis                   Up (healthy)              0.0.0.0:6379->6379/tcp
```

### 3. 查看日志

```bash
# 查看所有服务日志
docker-compose -f docker-compose-full.yml logs -f

# 查看特定服务日志
docker-compose -f docker-compose-full.yml logs -f chat-service
docker-compose -f docker-compose-full.yml logs -f conversation-service
```

## 服务访问地址

| 服务 | 地址 | 说明 |
|------|------|------|
| API Gateway | http://localhost:8080 | 统一入口 |
| Chat Service | http://localhost:8084 | 智能问答服务 |
| Conversation Service | http://localhost:8085 | 会话管理服务 |
| Nacos Console | http://localhost:8848/nacos | 服务注册中心（nacos/nacos） |
| MySQL | localhost:3306 | 数据库（root/root123） |
| Redis | localhost:6379 | 缓存 |
| Elasticsearch | http://localhost:9200 | 向量检索 |

## 健康检查

### 1. 检查服务健康状态

```bash
# API Gateway
curl http://localhost:8080/actuator/health

# Chat Service
curl http://localhost:8084/actuator/health

# Conversation Service
curl http://localhost:8085/actuator/health
```

### 2. 检查 Nacos 服务注册

访问 http://localhost:8848/nacos，登录后查看服务列表，应该看到：
- api-gateway
- chat-service
- conversation-service

## API 测试

### 1. 创建会话

```bash
curl -X POST http://localhost:8080/api/conversation/create \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{
    "kbId": 100,
    "title": "测试会话"
  }'
```

### 2. 保存消息

```bash
curl -X POST http://localhost:8080/api/conversation/1/message \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 1" \
  -d '{
    "role": "user",
    "content": "你好"
  }'
```

### 3. 获取上下文

```bash
curl http://localhost:8080/api/conversation/1/context?limit=20 \
  -H "X-User-Id: 1"
```

### 4. 查询会话列表

```bash
curl http://localhost:8080/api/conversation/list \
  -H "X-User-Id: 1"
```

## 监控与观测

### 1. Prometheus 指标

```bash
# Chat Service 指标
curl http://localhost:8084/actuator/prometheus

# Conversation Service 指标
curl http://localhost:8085/actuator/prometheus
```

### 2. 查看详细健康信息

```bash
curl http://localhost:8084/actuator/health | jq
```

响应示例：
```json
{
  "status": "UP",
  "components": {
    "db": {
      "status": "UP",
      "details": {
        "database": "MySQL",
        "validationQuery": "isValid()"
      }
    },
    "redis": {
      "status": "UP",
      "details": {
        "version": "7.0.0"
      }
    },
    "elasticsearch": {
      "status": "UP",
      "details": {
        "clusterName": "docker-cluster",
        "numberOfNodes": 1
      }
    }
  }
}
```

## 常用操作

### 停止服务

```bash
docker-compose -f docker-compose-full.yml down
```

### 重启服务

```bash
# 重启所有服务
docker-compose -f docker-compose-full.yml restart

# 重启特定服务
docker-compose -f docker-compose-full.yml restart chat-service
```

### 清理数据

```bash
# 停止并删除容器、网络
docker-compose -f docker-compose-full.yml down

# 删除数据卷（谨慎操作！）
docker-compose -f docker-compose-full.yml down -v
```

### 更新服务

```bash
# 重新构建并启动
docker-compose -f docker-compose-full.yml up -d --build chat-service
```

### 查看资源使用

```bash
docker stats aetherkb-chat-service aetherkb-conversation-service
```

## 故障排查

### 1. 服务启动失败

```bash
# 查看服务日志
docker-compose -f docker-compose-full.yml logs chat-service

# 进入容器调试
docker exec -it aetherkb-chat-service sh
```

### 2. 数据库连接失败

```bash
# 检查 MySQL 是否启动
docker ps | grep mysql

# 测试数据库连接
docker exec -it aetherkb-mysql mysql -uroot -proot123 -e "SHOW DATABASES;"
```

### 3. Redis 连接失败

```bash
# 测试 Redis 连接
docker exec -it aetherkb-redis redis-cli ping
```

### 4. Elasticsearch 启动慢

Elasticsearch 首次启动可能需要 1-2 分钟，耐心等待健康检查通过。

```bash
# 查看 ES 状态
curl http://localhost:9200/_cluster/health?pretty
```

### 5. Nacos 注册失败

```bash
# 检查 Nacos 日志
docker-compose -f docker-compose-full.yml logs nacos

# 访问 Nacos 控制台
open http://localhost:8848/nacos
```

## 性能调优

### 1. JVM 参数调整

在 `docker-compose-full.yml` 中修改 `JAVA_OPTS`：

```yaml
environment:
  - JAVA_OPTS=-Xms512m -Xmx1024m -XX:+UseZGC
```

### 2. 数据库连接池

在 `application.yml` 中调整 Druid 配置：

```yaml
spring:
  datasource:
    druid:
      max-active: 50
      min-idle: 10
```

### 3. Redis 连接池

```yaml
spring:
  data:
    redis:
      lettuce:
        pool:
          max-active: 20
          max-idle: 10
```

## 生产环境建议

### 1. 安全加固

- 修改默认密码（MySQL、Redis、Nacos）
- 启用 TLS/SSL
- 配置防火墙规则
- 使用 Secrets 管理敏感信息

### 2. 高可用

- MySQL 主从复制
- Redis Sentinel 或 Cluster
- Elasticsearch 多节点集群
- Nacos 集群模式

### 3. 监控告警

- 集成 Prometheus + Grafana
- 配置日志收集（ELK/EFK）
- 设置告警规则

### 4. 备份策略

```bash
# MySQL 备份
docker exec aetherkb-mysql mysqldump -uroot -proot123 aetherkb > backup.sql

# Redis 备份
docker exec aetherkb-redis redis-cli BGSAVE
```

## 开发环境快速启动

如果只需要启动基础设施服务（用于本地开发）：

```bash
# 只启动 MySQL、Redis、Elasticsearch、Nacos
docker-compose -f docker-compose-full.yml up -d mysql redis elasticsearch nacos

# 然后在 IDE 中启动应用服务
```

## 相关文档

- [conversation-service 集成实施总结](docs/TODO/conversation-service集成实施总结.md)
- [chat-service 测试文档](docs/Test/chat-service/README.md)
- [conversation-service 测试文档](docs/Test/conversation-service/README.md)

## 维护者

- 开发团队
- 最后更新：2026-04-07
