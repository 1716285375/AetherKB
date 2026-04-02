# Common 模块概述

## 1. 模块简介

Common 模块是 AetherKB 项目的公共基础模块，提供了项目中各服务共用的核心功能和工具类。该模块设计为可被其他模块依赖的基础组件，旨在减少代码重复、统一项目规范、提高开发效率。

## 2. 模块定位

- **基础依赖**：为其他服务模块提供基础功能
- **代码复用**：封装通用功能，避免重复开发
- **规范统一**：统一项目中的数据结构、异常处理、工具类等
- **测试覆盖**：提供完整的单元测试，确保功能稳定性

## 3. 技术栈

| 技术/依赖 | 版本 | 用途 |
|----------|------|------|
| Java | 25 | 开发语言 |
| Spring Boot | 4.0.5 | 基础框架 |
| Lombok | 1.18.44 | 简化代码 |
| MapStruct | 1.6.3 | 对象映射 |
| Spring Web | 4.0.5 | Web 相关功能 |
| Validation | 4.0.5 | 参数校验 |
| Redis | 4.0.5 | 缓存支持 |
| Jackson | 2.17.0 | JSON 处理 |
| JUnit 5 | 5.10.0 | 单元测试 |
| AssertJ | 3.24.2 | 断言库 |

## 4. 目录结构

```
common/
├── pom.xml                        # Maven 配置文件
└── src/
    ├── main/java/com/aetherkb/common/
    │   ├── config/                # 配置类
    │   │   ├── JacksonConfig.java  # Jackson 配置
    │   │   └── RedisConfig.java    # Redis 配置
    │   ├── constant/              # 常量定义
    │   │   ├── CommonConstants.java      # 通用常量
    │   │   ├── HttpHeaderConstants.java  # HTTP 头常量
    │   │   └── SecurityConstants.java    # 安全常量
    │   ├── dto/                   # 数据传输对象
    │   │   ├── PageRequest.java   # 分页请求
    │   │   ├── PageResponse.java  # 分页响应
    │   │   └── Result.java        # 统一返回结果
    │   ├── entity/                # 实体类
    │   │   └── BaseEntity.java    # 基础实体
    │   ├── enums/                 # 枚举类
    │   │   ├── DocumentStatusEnum.java  # 文档状态枚举
    │   │   ├── ErrorCodeEnum.java       # 错误码枚举
    │   │   └── TaskStatusEnum.java      # 任务状态枚举
    │   ├── exception/             # 异常处理
    │   │   ├── BusinessException.java     # 业务异常
    │   │   └── GlobalExceptionHandler.java # 全局异常处理
    │   └── utils/                 # 工具类
    │       ├── DateTimeUtils.java  # 日期时间工具
    │       ├── FileUtils.java      # 文件工具
    │       └── JsonUtils.java      # JSON 工具
    └── test/java/com/aetherkb/common/  # 单元测试
        ├── constant/              # 常量测试
        ├── dto/                   # DTO 测试
        ├── entity/                # 实体测试
        ├── enums/                 # 枚举测试
        ├── exception/             # 异常测试
        └── utils/                 # 工具类测试
```

## 5. 核心功能

### 5.1 统一返回结果（Result）
- 封装 API 响应格式
- 支持成功/失败状态
- 支持自定义错误码和消息
- 包含时间戳和请求 ID

### 5.2 分页功能
- 分页请求封装（PageRequest）
- 分页响应封装（PageResponse）
- 支持页码、页大小、排序等参数

### 5.3 异常处理
- 业务异常（BusinessException）
- 全局异常处理器（GlobalExceptionHandler）
- 统一错误码体系（ErrorCodeEnum）

### 5.4 基础实体
- 通用基础实体（BaseEntity）
- 包含 ID、创建时间、更新时间等通用字段

### 5.5 工具类
- 日期时间工具（DateTimeUtils）
- 文件工具（FileUtils）
- JSON 工具（JsonUtils）

### 5.6 常量定义
- 通用常量（CommonConstants）
- HTTP 头常量（HttpHeaderConstants）
- 安全常量（SecurityConstants）

### 5.7 配置类
- Jackson 配置（JacksonConfig）
- Redis 配置（RedisConfig）

## 6. 模块依赖关系

| 依赖模块 | 被依赖模块 | 说明 |
|----------|------------|------|
| common | user-service | 提供基础功能 |
| common | knowledge-service | 提供基础功能 |
| common | chat-service | 提供基础功能 |
| common | task-service | 提供基础功能 |
| common | conversation-service | 提供基础功能 |
| common | api-gateway | 提供基础功能 |

## 7. 版本历史

| 版本 | 时间 | 变更内容 |
|------|------|----------|
| 1.0.0 | 2026-04-01 | 初始版本 |

## 8. 后续规划

- 增加更多工具类（如加密工具、网络工具等）
- 完善配置中心集成
- 增加更多通用枚举和常量
- 优化性能和代码质量

## 9. 最佳实践

1. **统一使用 Result 类**：所有 API 接口都应使用 Result 类作为返回类型
2. **规范异常处理**：业务异常使用 BusinessException，系统异常由 GlobalExceptionHandler 处理
3. **合理使用工具类**：优先使用模块提供的工具类，避免重复开发
4. **遵循命名规范**：使用模块中定义的常量和枚举，保持代码一致性
5. **编写单元测试**：为新增功能编写单元测试，确保功能稳定性

## 10. 快速开始

### 10.1 依赖配置

在其他模块的 pom.xml 中添加依赖：

```xml
<dependency>
    <groupId>com.aetherkb</groupId>
    <artifactId>common</artifactId>
    <version>1.0.0-SNAPSHOT</version>
</dependency>
```

### 10.2 示例代码

#### 使用 Result 类

```java
// 成功返回
return Result.success();
return Result.success(data);
return Result.success("操作成功", data);

// 失败返回
return Result.error(ErrorCodeEnum.PARAM_ERROR);
return Result.error(400, "参数错误");
return Result.error(ErrorCodeEnum.PARAM_ERROR, "自定义错误消息");
```

#### 使用分页

```java
// 接收分页请求
@PostMapping("/list")
public Result<PageResponse<User>> list(@RequestBody PageRequest request) {
    // 处理分页逻辑
    return Result.success(PageResponse.of(users, total));
}
```

#### 抛出业务异常

```java
if (user == null) {
    throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND);
}
```

## 11. 总结

Common 模块是 AetherKB 项目的基础支撑模块，通过封装通用功能和工具类，为整个项目提供了统一的规范和基础服务。合理使用 Common 模块可以显著提高开发效率，减少代码重复，保证代码质量和一致性。