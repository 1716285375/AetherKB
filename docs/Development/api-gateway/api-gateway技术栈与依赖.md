# api-gateway 技术栈与依赖

## 1. 技术栈

| 技术 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 4.0.5 | 基础框架 |
| Spring Cloud Gateway | 2025.1.1 | 网关核心 |
| Spring Cloud Alibaba Nacos Discovery | 2025.1.0.0 | 服务注册与发现 |
| Spring Cloud Alibaba Nacos Config | 2025.1.0.0 | 配置中心 |
| Spring Cloud CircuitBreaker | 2025.1.1 | 熔断支持 |
| Resilience4j | 2.1.0 | 熔断实现 |
| Spring Cloud LoadBalancer | 2025.1.1 | 负载均衡 |
| JWT | 0.12.6 | 令牌验证 |
| Project Reactor | 3.6.0 | 响应式编程 |

## 2. 依赖配置

### 2.1 核心依赖

```xml
<dependencies>
    <!-- 公共模块 -->
    <dependency>
        <groupId>com.aetherkb</groupId>
        <artifactId>common</artifactId>
        <version>${project.version}</version>
    </dependency>

    <!-- Spring Cloud Gateway -->
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-gateway</artifactId>
    </dependency>

    <!-- Nacos Discovery -->
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
    </dependency>

    <!-- Nacos Config -->
    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-nacos-config</artifactId>
    </dependency>

    <!-- JWT -->
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-api</artifactId>
        <version>0.12.6</version>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-impl</artifactId>
        <version>0.12.6</version>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-jackson</artifactId>
        <version>0.12.6</version>
        <scope>runtime</scope>
    </dependency>

    <!-- CircuitBreaker -->
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-circuitbreaker-reactor-resilience4j</artifactId>
    </dependency>

    <!-- LoadBalancer -->
    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-loadbalancer</artifactId>
    </dependency>

    <!-- 测试依赖 -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
    <dependency>
        <groupId>io.projectreactor</groupId>
        <artifactId>reactor-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

### 2.2 父 pom.xml 依赖管理

在父项目的 `pom.xml` 中，需要配置以下依赖管理：

```xml
<dependencyManagement>
    <dependencies>
        <!-- Spring Cloud -->
        <dependency>
            <groupId>org.springframework.cloud</groupId>
            <artifactId>spring-cloud-dependencies</artifactId>
            <version>2025.1.1</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>

        <!-- Spring Cloud Alibaba -->
        <dependency>
            <groupId>com.alibaba.cloud</groupId>
            <artifactId>spring-cloud-alibaba-dependencies</artifactId>
            <version>2025.1.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

## 3. 依赖说明

### 3.1 Spring Cloud Gateway
- **用途**：提供网关核心功能，包括路由、过滤器等
- **特点**：基于 WebFlux 响应式编程模型，性能优异
- **替代方案**：Netflix Zuul（已停止维护）

### 3.2 Nacos Discovery
- **用途**：服务注册与发现
- **特点**：支持服务健康检查、动态服务列表
- **优势**：与 Spring Cloud 生态集成良好

### 3.3 Nacos Config
- **用途**：集中配置管理
- **特点**：支持动态配置更新、多环境配置
- **优势**：简化配置管理，提高系统可维护性

### 3.4 JWT
- **用途**：令牌验证
- **特点**：无状态、自包含
- **优势**：减少服务端存储压力，便于水平扩展

### 3.5 Resilience4j
- **用途**：熔断、限流等容错机制
- **特点**：轻量级、响应式
- **优势**：与 Spring Cloud CircuitBreaker 集成良好

### 3.6 LoadBalancer
- **用途**：服务负载均衡
- **特点**：支持多种负载均衡策略
- **优势**：提高系统可用性和扩展性

## 4. 版本兼容性

| 组件 | 版本 | 兼容的 Spring Boot 版本 | 兼容的 Spring Cloud 版本 |
|------|------|----------------------|------------------------|
| Spring Cloud Gateway | 2025.1.1 | 4.0.x | 2025.1.x |
| Nacos Discovery | 2025.1.0.0 | 4.0.x | 2025.1.x |
| Nacos Config | 2025.1.0.0 | 4.0.x | 2025.1.x |
| Resilience4j | 2.1.0 | 4.0.x | 2025.1.x |
| LoadBalancer | 2025.1.1 | 4.0.x | 2025.1.x |

## 5. 依赖管理最佳实践

### 5.1 版本统一管理
- 在父 pom.xml 中统一管理依赖版本
- 使用 `dependencyManagement` 确保版本一致性

### 5.2 按需引入
- 只引入必要的依赖
- 避免不必要的依赖导致的依赖冲突

### 5.3 定期更新
- 定期更新依赖版本，修复安全漏洞
- 测试版本兼容性，避免引入破坏性变更

### 5.4 依赖冲突处理
- 使用 `mvn dependency:tree` 分析依赖树
- 使用 `<exclusions>` 排除冲突依赖
- 明确指定冲突依赖的版本