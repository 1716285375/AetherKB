接下来最合理的是：**先实现 api-gateway（基础版）**，然后再进入 **knowledge-service**。

这不是保守路线，而是工程上最顺的路线。

原因有三点：

第一，项目总开发顺序本来就是 common → api-gateway → user-service → knowledge-service，你现在已经把 common 和 user-service 做完了，下一步自然应该补上统一入口层 。
第二，user-service 已经是整个系统的身份入口，后续知识库、对话、任务、聊天这些服务都要依赖认证信息；而 user-service 的集成文档也明确写了要通过 API 网关暴露接口、由网关统一处理认证、限流、日志等横切逻辑  。
第三，网关文档已经把路由、JWT 鉴权、限流、熔断、日志这些能力定义得很完整了，现在正好可以把 user-service 的 token 体系接进来，形成真正的“统一入口” 。

所以你现在最好的节奏是：

**user-service 完成 → api-gateway 基础认证闭环 → knowledge-service 异步文档链路**

下面我直接给你一份可落地的详细开发文档。

---

# AetherKB 下一阶段开发文档：api-gateway 基础版

## 1. 模块定位

api-gateway 是整个系统的**统一流量入口**，负责：

* 路由转发
* JWT 鉴权
* 白名单放行
* 用户身份透传
* 请求日志
* 后续可扩展限流、熔断、灰度等能力

项目文档中已经明确说明，网关是微服务统一入口，核心功能包括路由、JWT、限流、熔断和请求日志 。

---

## 2. 当前阶段目标

你这一阶段不要一口气把网关做成“全功能版”，而是先做一个**最小可用闭环（MVP）**：

### 第一阶段必须完成

1. 网关服务能启动
2. 能注册到 Nacos
3. 能把 `/api/user/**` 正确转发给 user-service
4. 登录 / 注册 / refresh 放行
5. 其他请求校验 Bearer Token
6. 从 token 中解析 userId
7. 把 `X-User-Id` 透传给下游服务
8. 有基础请求日志
9. 有基础 fallback 响应

### 第二阶段再做

1. Redis 限流
2. Resilience4j 熔断
3. 全链路 requestId
4. 网关统一异常结构
5. 与 knowledge-service / chat-service 的路由整合

---

## 3. 你为什么现在要先做网关

### 3.1 让系统从“单服务能跑”升级为“微服务体系能跑”

现在 user-service 只是单模块完成。
真正的微服务项目不是“每个服务自己能跑”，而是：

> 用户请求先进入网关，再由网关完成认证、转发、限流、日志。

### 3.2 为后面的 knowledge-service 铺路

knowledge-service 上传文档、创建知识库时，都要知道当前用户是谁。
最自然的做法不是每个服务自己再去解析 JWT，而是：

* 网关统一验 token
* 网关解析 userId
* 下游服务直接读 `X-User-Id`

网关文档里的 `AuthFilter` 也是按这个思路设计的 。

### 3.3 验证 user-service 是否真的“可集成”

你 user-service 虽然实现了注册、登录、refresh、logout、info，但真正工程价值在于：

* token 能不能被其他模块识别
* 网关能不能正确放行和拦截
* 用户身份能不能稳定透传

这一步一做，你的项目就从“单体风格模块实现”升级到“真正微服务联调”。

---

# 4. api-gateway 开发总方案

---

## 4.1 目录结构建议

```text
api-gateway
├── src/main/java/com/aetherkb/gateway
│   ├── config
│   │   ├── GatewayConfig.java
│   │   └── SecurityIgnoreConfig.java
│   ├── filter
│   │   ├── AuthFilter.java
│   │   ├── LoggingFilter.java
│   │   └── RequestIdFilter.java
│   ├── util
│   │   └── JwtUtil.java
│   ├── controller
│   │   └── FallbackController.java
│   └── GatewayApplication.java
├── src/main/resources
│   ├── application.yml
│   └── bootstrap.yml（如果你单独使用配置中心）
└── pom.xml
```

这个结构和项目文档里的网关职责、过滤器、工具类、降级控制器是一致的 。

---

## 4.2 依赖配置

根据网关文档，核心依赖至少包括：

* Spring Cloud Gateway
* Nacos Discovery
* Nacos Config
* JWT
* Resilience4j CircuitBreaker
* LoadBalancer

项目文档已经给了网关依赖清单 。

### 推荐你当前最小依赖

```xml
<dependencies>
    <dependency>
        <groupId>com.aetherkb</groupId>
        <artifactId>common</artifactId>
        <version>${project.version}</version>
    </dependency>

    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-gateway</artifactId>
    </dependency>

    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
    </dependency>

    <dependency>
        <groupId>com.alibaba.cloud</groupId>
        <artifactId>spring-cloud-starter-alibaba-nacos-config</artifactId>
    </dependency>

    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-api</artifactId>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-impl</artifactId>
        <scope>runtime</scope>
    </dependency>
    <dependency>
        <groupId>io.jsonwebtoken</groupId>
        <artifactId>jjwt-jackson</artifactId>
        <scope>runtime</scope>
    </dependency>

    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-circuitbreaker-reactor-resilience4j</artifactId>
    </dependency>

    <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-starter-loadbalancer</artifactId>
    </dependency>
</dependencies>
```

---

## 4.3 application.yml 配置

你先把最小路由跑通，只接 user-service。

文档里已经给了标准示例：`/api/user/**` 路由到 `lb://user-service`，并保留 CircuitBreaker 扩展位 。

### 推荐基础配置

```yaml
server:
  port: 8080

spring:
  application:
    name: api-gateway
  cloud:
    nacos:
      discovery:
        server-addr: localhost:8848
      config:
        server-addr: localhost:8848
        file-extension: yaml
    gateway:
      discovery:
        locator:
          enabled: false
      routes:
        - id: user-service
          uri: lb://user-service
          predicates:
            - Path=/api/user/**
          filters:
            - name: CircuitBreaker
              args:
                name: userService
                fallbackUri: forward:/fallback/user

logging:
  level:
    org.springframework.cloud.gateway: INFO
    com.aetherkb.gateway: DEBUG

jwt:
  secret: ${JWT_SECRET:your-secret-key}
```

### 你当前只先接 user-service

别一次性把 knowledge、task、chat 全挂上。
先打通 `/api/user/register`、`/api/user/login`、`/api/user/info` 这条链。

---

## 4.4 主启动类

```java
@SpringBootApplication
@EnableDiscoveryClient
public class GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }
}
```

这个和文档一致 。

---

# 5. 核心开发步骤

---

## Step 1：先实现 JwtUtil

### 目标

网关不负责签发 token，但要能：

* 解析 token
* 校验 token
* 获取 userId

文档里已经有 `JwtUtil` 示例，核心方法是：

* `parseToken`
* `validateToken`
* `getUserIdFromToken` 

### 注意事项

1. **网关和 user-service 的 JWT secret 必须一致**
2. 最好统一 claim 命名，不要一个叫 `subject`，一个叫 `userId`，到处不统一
3. 不要在多个服务各自随便定义 JWT 解析规则

### 建议

把 JWT claim 结构现在就统一下来：

* `sub`：userId
* `username`
* `roles`
* `type`

这样后面 chat-service、knowledge-service 也更好对接。

---

## Step 2：实现白名单配置

### 目标

登录、注册、refresh 不需要 token，其余接口需要 token。

文档里的白名单路径包括：

* `/api/user/login`
* `/api/user/register`
* `/api/user/refresh`
* `/fallback`
* `/actuator` 

### 建议做法

把白名单抽成单独常量或配置类，不要硬编码在 filter 里面一长串字符串。

例如：

```java
public final class SecurityIgnoreConfig {
    public static final List<String> WHITE_LIST = List.of(
        "/api/user/login",
        "/api/user/register",
        "/api/user/refresh",
        "/fallback",
        "/actuator"
    );
}
```

### 为什么要这么做

因为后面 knowledge-service 可能也会有公开接口，比如公共知识库查询，这时候你不会把白名单逻辑写得乱七八糟。

---

## Step 3：实现 AuthFilter

这是当前阶段最核心的类。

### 功能

1. 判断请求是否在白名单
2. 读取 Authorization
3. 检查 Bearer Token
4. 校验 token
5. 解析 userId
6. 透传 `X-User-Id`
7. 放行到下游服务

项目文档中的 `AuthFilter` 已经给了完整方向 。

### 你要特别注意的坑

#### 坑 1：不要只校验 JWT 格式，不校验 Redis 黑名单

如果 user-service 设计了黑名单机制，那么网关如果只解析 JWT，不查黑名单，就会出现：

* 用户 logout 后 token 仍然可用

这是 user-service 和 gateway 联动时最容易漏掉的点。
你的 user-service 安全设计里已经明确写了令牌黑名单和 Redis 过期管理 。

### 解决方案

有两种方案：

#### 方案 A：网关调用 user-service 验证接口

优点：

* 单一真相来源
* 黑名单逻辑在 user-service 统一管理

缺点：

* 增加一次网络调用

#### 方案 B：网关共享 Redis + JWT 规则，自行校验

优点：

* 性能高
* 减少链路

缺点：

* 鉴权逻辑分散

### 当前学习项目推荐

**先用方案 B**，即：

* 网关解析 JWT
* 网关查 Redis 黑名单
* 网关透传 userId

这样更容易做起来。

---

## Step 4：实现 LoggingFilter

文档里已经给了基础日志过滤器设计：

* 记录 method
* path
* clientIp
* duration
* statusCode 

### 你应该做的增强

除了文档里的基础字段，再补一个 `requestId`。

这样每次请求都能打出：

* requestId
* path
* method
* userId（如果有）
* status
* 耗时

### 为什么重要

后面你做 knowledge-service 上传文档、task-service 异步任务时，日志链路会很长，没有 requestId 很难追踪。

---

## Step 5：实现 FallbackController

当前最小版本只需要：

* `/fallback/user`

文档里已经给了 user 和 knowledge 的 fallback 示例 。

### 推荐返回格式

继续复用 common 的统一返回对象，不要手写 Map 或随意 JSON 字符串。
这样风格才统一。

---

## Step 6：打通 user-service 联调

你现在要真实验证这几条链路：

### 公开接口

* `POST /api/user/register`
* `POST /api/user/login`
* `POST /api/user/refresh`

### 受保护接口

* `GET /api/user/info`
* `PUT /api/user/update`
* `POST /api/user/logout`

这些接口在 user-service 接口设计文档里都已经定义清楚了 。

### 联调目标

1. 不带 token 调公开接口，成功
2. 不带 token 调保护接口，401
3. 带合法 token 调保护接口，成功
4. logout 后 token 失效
5. 黑名单 token 再次访问失败

如果你这 5 条都跑通了，说明：

* user-service 不是孤立模块
* gateway 认证闭环已经成立
* 微服务统一入口真的有了

---

# 6. api-gateway 阶段的测试文档

## 6.1 单元测试

### AuthFilter

测试场景：

* 白名单路径直接放行
* 无 token 返回 401
* 非 Bearer 格式返回 401
* 非法 token 返回 401
* 正常 token 成功透传 `X-User-Id`

### JwtUtil

测试场景：

* 正常 token 解析
* 过期 token
* 非法签名 token

### LoggingFilter

测试场景：

* 正常记录请求日志
* 能正确输出耗时和状态码

---

## 6.2 集成测试

建议使用：

* `@SpringBootTest`
* `WebTestClient`

重点验证：

* 路由是否正确转发到 user-service
* 401 / 200 状态是否符合预期
* fallback 是否生效

---

## 6.3 手工联调

推荐你用 Postman / Apifox 测这些链路：

### 场景 1：注册

`POST /api/user/register`

### 场景 2：登录

`POST /api/user/login`
拿到 accessToken

### 场景 3：访问当前用户信息

`GET /api/user/info`
Header:
`Authorization: Bearer <accessToken>`

### 场景 4：登出

`POST /api/user/logout`

### 场景 5：使用登出前 token 再访问 info

应该失败

---

# 7. api-gateway 阶段最容易踩的坑

## 坑 1：路径前缀处理混乱

特别是：

* gateway 路由 Path
* StripPrefix
* user-service controller path
* server.servlet.context-path

一旦不统一，就会出现：

* 明明服务在，接口全 404

### 建议

你现在统一采用：

* 网关暴露 `/api/user/**`
* user-service controller 也是 `/api/user/**`
* 不要再叠加额外 context-path

---

## 坑 2：gateway 和 user-service 的 JWT secret 不一致

结果就是：

* 登录能拿 token
* 网关一验证全部 401

### 建议

先用统一配置源，至少本地开发时保持完全一致。

---

## 坑 3：logout 后 token 仍然能用

根因通常是：

* user-service 写了黑名单
* 网关没查黑名单

这个坑非常常见。

---

## 坑 4：过滤器顺序问题

日志过滤器、鉴权过滤器、限流过滤器如果顺序乱了，会出现：

* 未认证请求没有日志
* 已拦截请求没有 requestId
* 状态码不正确

### 建议

顺序大致：

1. RequestId
2. Logging
3. Auth

---

## 坑 5：用 MVC 思维写 Gateway

Spring Cloud Gateway 是 **WebFlux 风格**，不是传统 MVC。
所以：

* 过滤器是 `Mono<Void>`
* 请求改写要用 mutate
* 不能按传统 servlet filter 那套硬写

这个你写的时候要有意识。

---

# 8. 完成 api-gateway 后，下一步做什么

当你把 gateway 基础版打通之后，**下一模块就是 knowledge-service**。

原因：

* 认证入口已经有了
* 用户身份透传也有了
* 现在可以安全地做“用户创建知识库 / 上传文档 / 异步解析”

knowledge-service 在项目里是核心亮点模块，负责：

* 文档上传
* Tika 解析
* 切片
* RabbitMQ 投递
* 状态追踪 

所以整体顺序就变成：

1. common ✅
2. user-service ✅
3. api-gateway（当前要做）
4. knowledge-service
5. task-service
6. chat-service
7. conversation-service 收尾整理

---

# 9. 你现在就按这个开发计划执行

## 第 1 天

* 建 api-gateway 模块目录
* 配 pom.xml
* 配 application.yml
* 启动并注册到 Nacos

## 第 2 天

* 写 JwtUtil
* 写白名单配置
* 写 AuthFilter
* 打通 register/login/refresh 放行

## 第 3 天

* 打通 info/update/logout 的鉴权链路
* 透传 `X-User-Id`
* 联调 user-service

## 第 4 天

* 写 LoggingFilter
* 写 FallbackController
* 补基础测试

## 第 5 天

* 用 Postman / Apifox 全链路回归
* 修正路径、header、黑名单等联调问题
* 形成“网关 + 用户服务”的最小闭环

---

如果你愿意，我下一条可以直接给你：

**“api-gateway 从 0 到 1 的实现清单：需要创建哪些类、每个类先写什么、接口怎么联调、测试怎么跑”**。
