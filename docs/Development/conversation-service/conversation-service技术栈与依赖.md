# conversation-service 技术栈与依赖

## 1. 核心技术栈

### 1.1 基础框架

- **Spring Boot**: 4.0.5
  - 提供自动配置和快速开发能力
  - 内嵌 Tomcat 服务器
  - 统一的应用程序生命周期管理

- **Java**: 25
  - 最新 LTS 版本，长期支持
  - 现代化的语言特性
  - 更好的性能表现

### 1.2 微服务治理

- **Spring Cloud Alibaba**
  - Nacos Discovery: 服务注册与发现
  - Spring Cloud LoadBalancer: 客户端负载均衡
  - OpenFeign: 声明式 HTTP 客户端

- **Nacos**: 2.x
  - 服务注册中心
  - 配置管理中心
  - 服务健康检查

### 1.3 数据持久化

- **MySQL**: 8.0+
  - 关系型数据库
  - InnoDB 存储引擎
  - UTF8MB4 字符集支持

- **MyBatis-Plus**: 3.5.16
  - MyBatis 增强工具
  - 通用 CRUD 操作
  - 分页插件支持
  - Spring Boot 4 专用 starter（mybatis-plus-spring-boot4-starter）

- **Druid**: 1.2.x
  - 数据库连接池
  - SQL 监控
  - 防御 SQL 注入

### 1.4 缓存

- **Redis**: 7.0+
  - 会话上下文缓存
  - 热点数据加速
  - TTL 过期策略

- **Spring Data Redis**
  - Redis 操作封装
  - 序列化支持
  - 连接池管理

### 1.5 API 网关

- **Spring Cloud Gateway**
  - 路由转发
  - 请求过滤
  - 限流熔断

## 2. Maven 依赖配置

### 2.1 pom.xml 核心依赖

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.aetherkb</groupId>
        <artifactId>aetherkb-parent</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>conversation-service</artifactId>
    <name>conversation-service</name>
    <description>会话管理服务</description>

    <dependencies>
        <!-- Common 模块 -->
        <dependency>
            <groupId>com.aetherkb</groupId>
            <artifactId>common</artifactId>
            <version>${project.version}</version>
        </dependency>

        <!-- Spring Boot Starter Web -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>

        <!-- Spring Cloud Alibaba Nacos Discovery -->
        <dependency>
            <groupId>com.alibaba.cloud</groupId>
            <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
        </dependency>

        <!-- MyBatis Plus (Spring Boot 4) -->
        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-spring-boot4-starter</artifactId>
        </dependency>

        <!-- MySQL Driver -->
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
            <scope>runtime</scope>
        </dependency>

        <!-- Druid Connection Pool -->
        <dependency>
            <groupId>com.alibaba</groupId>
            <artifactId>druid-spring-boot-3-starter</artifactId>
        </dependency>

        <!-- Spring Data Redis -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>

        <!-- Redis Connection Pool -->
        <dependency>
            <groupId>org.apache.commons</groupId>
            <artifactId>commons-pool2</artifactId>
        </dependency>

        <!-- Spring Cloud OpenFeign -->
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-starter-openfeign</artifactId>
        </dependency>

        <!-- Validation -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-validation</artifactId>
        </dependency>

        <!-- Lombok -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>

        <!-- Test Dependencies -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-test</artifactId>
            <scope>test</scope>
        </dependency>

        <!-- Testcontainers for Integration Tests -->
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>junit-jupiter</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>mysql</artifactId>
            <scope>test</scope>
        </dependency>
        <dependency>
            <groupId>org.testcontainers</groupId>
            <artifactId>redis</artifactId>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
                <configuration>
                    <excludes>
                        <exclude>
                            <groupId>org.projectlombok</groupId>
                            <artifactId>lombok</artifactId>
                        </exclude>
                    </excludes>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```

### 2.2 依赖说明

#### Common 模块

`common` 模块提供：
- 统一的 Result 响应格式
- 全局异常处理
- 分页工具类
- 通用工具方法
- 基础实体类

#### Spring Boot Starter Web

提供：
- RESTful API 支持
- JSON 序列化/反序列化
- 参数校验
- 拦截器机制

#### Nacos Discovery

实现：
- 服务自动注册
- 服务发现
- 健康检查
- 元数据管理

#### MyBatis-Plus

增强功能：
- 通用 Mapper
- 条件构造器
- 分页插件
- 逻辑删除
- 自动填充

#### Redis

使用场景：
- 会话上下文缓存
- 热点数据加速
- 临时数据存储

#### OpenFeign

用于：
- 声明式 HTTP 客户端
- 与 chat-service 通信
- 负载均衡
- 熔断降级（可选）

## 3. 版本兼容性

### 3.1 主要组件版本

| 组件 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 4.0.5 | 主框架版本 |
| Spring Cloud | 2025.1.1 | 微服务框架 |
| Spring Cloud Alibaba | 2025.1.0.0 | 阿里云微服务组件 |
| Java | 25 | JDK 版本 |
| MyBatis-Plus | 3.5.16 | ORM 框架（使用 spring-boot4-starter） |
| MySQL Connector | 9.6.0 | 数据库驱动 |
| Redis | 6.0+ | 缓存中间件 |
| Nacos | 2.3.x | 服务注册中心 |
| Lombok | 1.18.44 | 代码简化工具 |
| MapStruct | 1.6.3 | 对象映射工具 |
| Testcontainers | 1.21.3 | 集成测试框架 |

### 3.2 版本管理建议

- 使用父 POM 统一管理版本号
- 避免在子模块中硬编码版本
- 定期更新依赖以修复安全漏洞
- 升级前充分测试兼容性

## 4. 开发工具推荐

### 4.1 IDE

- **IntelliJ IDEA 2024.3+**
  - Spring Boot 4 支持
  - MyBatis 插件
  - Database 工具
  - Redis 插件
  - JDK 25 支持

### 4.2 调试工具

- **Postman / Apifox**
  - API 测试
  - 接口文档
  - 自动化测试

- **Redis Desktop Manager**
  - Redis 数据查看
  - 缓存调试

- **MySQL Workbench**
  - 数据库管理
  - SQL 编写
  - 性能分析

### 4.3 构建工具

- **Maven 3.6+**
  - 依赖管理
  - 项目构建
  - 生命周期管理

## 5. 环境要求

### 5.1 开发环境

- JDK 25
- Maven 3.9+
- MySQL 8.0+
- Redis 6.0+
- Nacos 2.3.x
- Docker（可选，用于容器化）

### 5.2 生产环境

- JDK 25（推荐使用 Oracle JDK 或 OpenJDK）
- MySQL 8.0+（主从复制）
- Redis 6.0+（哨兵或集群模式）
- Nacos 2.3.x（集群部署）
- Docker + Kubernetes（容器编排）

## 6. 依赖冲突解决

### 6.1 常见问题

1. **Spring Cloud 版本不兼容**
   - 确保 Spring Boot 和 Spring Cloud 版本匹配
   - 参考官方版本对应关系表

2. **MyBatis-Plus 与 MyBatis 冲突**
   - 不要同时引入 MyBatis 和 MyBatis-Plus
   - 使用 MyBatis-Plus 提供的 starter

3. **Redis 客户端冲突**
   - 统一使用 Lettuce（Spring Boot 默认）
   - 避免混用 Jedis 和 Lettuce

### 6.2 解决方法

```xml
<!-- 排除传递依赖 -->
<dependency>
    <groupId>com.example</groupId>
    <artifactId>some-library</artifactId>
    <exclusions>
        <exclusion>
            <groupId>conflict-group</groupId>
            <artifactId>conflict-artifact</artifactId>
        </exclusion>
    </exclusions>
</dependency>
```

## 7. 性能优化建议

### 7.1 数据库连接池

```yaml
spring:
  datasource:
    druid:
      initial-size: 5
      min-idle: 5
      max-active: 20
      max-wait: 60000
      time-between-eviction-runs-millis: 60000
      min-evictable-idle-time-millis: 300000
```

### 7.2 Redis 连接池

```yaml
spring:
  data:
    redis:
      lettuce:
        pool:
          max-active: 8
          max-idle: 8
          min-idle: 0
          max-wait: -1ms
```

### 7.3 MyBatis-Plus 优化

- 启用二级缓存（谨慎使用）
- 合理设置分页大小
- 避免 N+1 查询问题
- 使用批量操作

## 8. 安全考虑

### 8.1 依赖安全

- 定期运行 `mvn dependency-check:check`
- 订阅安全公告
- 及时更新有漏洞的依赖

### 8.2 配置安全

- 敏感信息使用环境变量
- 数据库密码加密存储
- Redis 启用认证
- Nacos 启用权限控制

## 9. Spring Boot 4 迁移注意事项

### 9.1 Jakarta EE 命名空间

Spring Boot 4 使用 Jakarta EE 10+，所有 `javax.*` 包名改为 `jakarta.*`：

```java
// Spring Boot 3.x
import javax.validation.constraints.NotNull;

// Spring Boot 4.x
import jakarta.validation.constraints.NotNull;
```

### 9.2 MyBatis-Plus Starter

使用专用的 Spring Boot 4 starter：

```xml
<!-- 错误：Spring Boot 3.x -->
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-spring-boot3-starter</artifactId>
</dependency>

<!-- 正确：Spring Boot 4.x -->
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-spring-boot4-starter</artifactId>
</dependency>
```

### 9.3 JDK 25 特性

JDK 25 带来的改进：
- ZGC 成为默认垃圾回收器
- 虚拟线程（Virtual Threads）成熟稳定
- 更好的性能表现
- 模式匹配增强

### 9.4 Testcontainers Redis

Redis 容器建议使用 GenericContainer：

```java
// 推荐方式
@Container
static GenericContainer<?> redis = new GenericContainer<>("redis:7.0")
        .withExposedPorts(6379);
```

## 10. 相关文档

- [模块概述](./conversation-service模块概述.md)
- [架构设计](./conversation-service架构设计.md)
- [核心功能实现](./conversation-service核心功能实现.md)
- [配置与集成](./conversation-service配置与集成.md)
