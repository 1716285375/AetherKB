# Task Service 技术栈与依赖

## 1. 核心技术栈

### 1.1 基础框架

- **Spring Boot 4.0.5**：应用框架
- **Spring Cloud 2025.1.1**：微服务治理
- **JDK 21**：Java 运行时

### 1.2 数据存储

- **MySQL 8.4**：任务状态、元数据存储
- **Elasticsearch 8.x**：向量文档存储和检索
- **MyBatis-Plus 3.5.5**：ORM 框架

### 1.3 消息队列

- **Kafka 3.x**：向量化任务消息队列
- **Spring Kafka**：Kafka 客户端封装

### 1.4 服务治理

- **Nacos Discovery**：服务注册与发现
- **Spring Cloud Gateway**：API 网关（外部）

### 1.5 通信协议

- **WebClient (WebFlux)**：调用 Embedding 服务
- **WebSocket**：任务进度实时推送

## 2. Maven 依赖配置

### 2.1 核心依赖

```xml
<dependencies>
    <!-- Common 模块 -->
    <dependency>
        <groupId>com.aetherkb</groupId>
        <artifactId>common</artifactId>
        <version>${project.version}</version>
    </dependency>

    <!-- Spring Boot Web -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>

    <!-- Spring Boot WebFlux (用于 WebClient) -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-webflux</artifactId>
    </dependency>

    <!-- Spring Kafka -->
    <dependency>
        <groupId>org.springframework.kafka</groupId>
        <artifactId>spring-kafka</artifactId>
    </dependency>

    <!-- Spring Data Elasticsearch -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-elasticsearch</artifactId>
    </dependency>

    <!-- MySQL -->
    <dependency>
        <groupId>com.mysql</groupId>
        <artifactId>mysql-connector-j</artifactId>
        <scope>runtime</scope>
    </dependency>

    <!-- MyBatis-Plus -->
    <dependency>
        <groupId>com.baomidou</groupId>
        <artifactId>mybatis-plus-boot-starter</artifactId>
        <version>3.5.5</version>
    </dependency>

    <!-- Nacos Discovery -->
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
    </dependency>

    <!-- WebSocket -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-websocket</artifactId>
    </dependency>
</dependencies>
```

### 2.2 增强依赖

```xml
<dependencies>
    <!-- Validation -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>

    <!-- Actuator -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-actuator</artifactId>
    </dependency>

    <!-- Resilience4j (熔断、重试) -->
    <dependency>
        <groupId>io.github.resilience4j</groupId>
        <artifactId>resilience4j-spring-boot3</artifactId>
        <version>2.1.0</version>
    </dependency>

    <!-- Lombok -->
    <dependency>
        <groupId>org.projectlombok</groupId>
        <artifactId>lombok</artifactId>
        <optional>true</optional>
    </dependency>

    <!-- MapStruct -->
    <dependency>
        <groupId>org.mapstruct</groupId>
        <artifactId>mapstruct</artifactId>
        <version>1.5.5.Final</version>
    </dependency>
</dependencies>
```

### 2.3 测试依赖

```xml
<dependencies>
    <!-- Spring Boot Test -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>

    <!-- Testcontainers -->
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>testcontainers</artifactId>
        <version>1.20.4</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>junit-jupiter</artifactId>
        <version>1.20.4</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>mysql</artifactId>
        <version>1.20.4</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>kafka</artifactId>
        <version>1.20.4</version>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>org.testcontainers</groupId>
        <artifactId>elasticsearch</artifactId>
        <version>1.20.4</version>
        <scope>test</scope>
    </dependency>
</dependencies>
```

## 3. 依赖说明

### 3.1 为什么需要 WebFlux

虽然 task-service 主要使用 Spring MVC，但调用 Embedding 服务时使用 WebClient（响应式 HTTP 客户端），原因：

- **非阻塞 I/O**：Embedding 调用可能耗时较长，WebClient 不会阻塞线程
- **超时控制**：WebClient 内置超时机制
- **重试支持**：配合 Resilience4j 实现优雅重试

### 3.2 为什么需要 Resilience4j

Embedding 服务是外部依赖，可能出现：

- 网络超时
- 服务不可用
- 响应缓慢

Resilience4j 提供：

- **Timeout**：设置调用超时
- **Retry**：自动重试失败请求
- **CircuitBreaker**：熔断保护，防止雪崩
- **Fallback**：降级处理

### 3.3 为什么需要 Testcontainers

Task Service 强依赖三个外部服务：

- MySQL：任务状态存储
- Kafka：消息消费
- Elasticsearch：向量存储

Testcontainers 可以在测试时自动启动这些服务的容器实例，保证：

- 测试环境隔离
- 无需手动搭建环境
- 测试结果可靠

## 4. 版本兼容性

| 组件 | 版本 | 说明 |
|------|------|------|
| Spring Boot | 4.0.5 | 父 POM 管理 |
| Spring Cloud | 2025.1.1 | 父 POM 管理 |
| JDK | 25 | 必需 |
| MyBatis-Plus | 3.5.5 | 兼容 Spring Boot 4 |
| Testcontainers | 1.20.4 | 最新稳定版 |
| Resilience4j | 2.1.0 | 支持 Spring Boot 3/4 |
| MapStruct | 1.5.5 | 对象映射 |

## 5. 可选依赖

### 5.1 任务调度（第二阶段）

如果需要定时清理过期任务，可以添加：

```xml
<!-- XXL-Job -->
<dependency>
    <groupId>com.xuxueli</groupId>
    <artifactId>xxl-job-core</artifactId>
    <version>2.4.0</version>
</dependency>

<!-- 或 Quartz -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-quartz</artifactId>
</dependency>
```

### 5.2 监控告警（可选）

```xml
<!-- Prometheus -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
</dependency>
```

## 6. 依赖冲突处理

### 6.1 Spring Cloud 版本管理

所有 Spring Cloud 相关依赖由父 POM 的 dependencyManagement 统一管理，不要显式指定版本号：

```xml
<!-- 正确 -->
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
</dependency>

<!-- 错误：不要指定 version -->
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
    <version>xxx</version>
</dependency>
```

### 6.2 Elasticsearch 客户端

Spring Boot 4.0.5 默认管理 Elasticsearch 客户端版本，确保与 ES 服务器版本兼容：

- ES 8.x：使用 spring-data-elasticsearch 5.x
- ES 7.x：使用 spring-data-elasticsearch 4.x

## 7. 构建配置

### 7.1 Maven 插件

```xml
<build>
    <plugins>
        <!-- Spring Boot Maven Plugin -->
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

        <!-- MapStruct 编译器插件 -->
        <plugin>
            <groupId>org.apache.maven.plugins</groupId>
            <artifactId>maven-compiler-plugin</artifactId>
            <configuration>
                <annotationProcessorPaths>
                    <path>
                        <groupId>org.mapstruct</groupId>
                        <artifactId>mapstruct-processor</artifactId>
                        <version>1.5.5.Final</version>
                    </path>
                    <path>
                        <groupId>org.projectlombok</groupId>
                        <artifactId>lombok</artifactId>
                        <version>${lombok.version}</version>
                    </path>
                </annotationProcessorPaths>
            </configuration>
        </plugin>
    </plugins>
</build>
```

## 8. 相关文档

- [task-service 模块概述](./task-service模块概述.md)
- [task-service 架构设计](./task-service架构设计.md)
- [task-service 核心功能实现](./task-service核心功能实现.md)
