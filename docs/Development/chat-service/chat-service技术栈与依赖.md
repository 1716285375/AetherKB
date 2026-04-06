# chat-service 技术栈与依赖

## 1. 核心依赖清单

### 1.1 项目内部依赖

```xml
<dependency>
    <groupId>com.aetherkb</groupId>
    <artifactId>common</artifactId>
    <version>${project.version}</version>
</dependency>
```

说明：复用 common 模块提供的通用工具类、异常处理、统一返回结果等基础能力。

### 1.2 Spring Boot 核心依赖

```xml
<!-- Web 服务支持 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>

<!-- 响应式编程支持（用于流式输出） -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-webflux</artifactId>
</dependency>

<!-- WebSocket 支持 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-websocket</artifactId>
</dependency>
```

### 1.3 数据存储依赖

```xml
<!-- Elasticsearch 客户端 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-elasticsearch</artifactId>
</dependency>

<!-- Redis 缓存 -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-redis</artifactId>
</dependency>

<!-- MySQL 驱动 -->
<dependency>
    <groupId>com.mysql</groupId>
    <artifactId>mysql-connector-j</artifactId>
</dependency>

<!-- MyBatis Plus -->
<dependency>
    <groupId>com.baomidou</groupId>
    <artifactId>mybatis-plus-boot-starter</artifactId>
    <version>3.5.7</version>
</dependency>
```

### 1.4 微服务治理依赖

```xml
<!-- Nacos 服务发现 -->
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
</dependency>

<!-- OpenFeign 服务调用 -->
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-openfeign</artifactId>
</dependency>
```

## 2. 依赖选择策略

### 2.1 MVP 阶段推荐依赖

第一版开发建议保留最核心的依赖，避免过度引入复杂功能：

- common 模块（基础能力复用）
- spring-boot-starter-web（HTTP 接口）
- spring-boot-starter-webflux（流式响应）
- spring-boot-starter-websocket（WebSocket 推送）
- spring-boot-starter-data-elasticsearch（向量检索）
- spring-boot-starter-data-redis（上下文缓存）
- mysql-connector-j（数据持久化）
- mybatis-plus-boot-starter（ORM 框架）
- nacos-discovery（服务注册）
- openfeign（服务间调用）

### 2.2 可选依赖说明

以下依赖可根据实际需求选择性引入：

- **spring-ai-core**：如果需要使用 Spring AI 的高级抽象层，可以引入。但当前方案直接调用 Python LLM 服务更轻量。
- **resilience4j**：如果需要更精细的熔断降级控制，可参考大模型接入层文档集成 Resilience4j CircuitBreaker + Retry。

## 3. 版本兼容性

### 3.1 Spring Boot 版本

建议使用 Spring Boot 3.x 版本，确保与 Spring Cloud Alibaba 的兼容性。

### 3.2 MyBatis Plus 版本

推荐使用 3.5.7 或更高版本，该版本稳定且功能完善。

### 3.3 Elasticsearch 客户端版本

spring-boot-starter-data-elasticsearch 会自动管理 Elasticsearch 客户端版本，确保与 ES 服务器版本兼容。

## 4. 依赖冲突处理

### 4.1 常见问题

如果项目中出现依赖冲突，可通过以下方式解决：

1. 使用 `mvn dependency:tree` 查看依赖树
2. 在 pom.xml 中使用 `<exclusions>` 排除冲突依赖
3. 通过 `<dependencyManagement>` 统一管理版本

### 4.2 示例配置

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-elasticsearch</artifactId>
    <exclusions>
        <exclusion>
            <groupId>commons-logging</groupId>
            <artifactId>commons-logging</artifactId>
        </exclusion>
    </exclusions>
</dependency>
```

## 5. 相关文档

- [大模型接入层设计](../knowledge-service/knowledge-service-设计指南.md)
- [common 模块概述](../../Code/common/common模块概述.md)
