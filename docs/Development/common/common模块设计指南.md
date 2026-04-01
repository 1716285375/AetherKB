# common 模块设计指南

## 核心原则

> **common 模块不是"杂物间"，而是"跨服务共享的基础设施层"。**

common 模块是 AetherKB 项目的基础模块，包含所有服务共享的工具类、配置、实体类和通用功能。该模块被其他所有服务模块依赖，提供了项目的基础支撑。

## 适合放进 common 的内容

这些内容满足两个条件：
- 多个服务都会用
- 不依赖某个具体业务服务

### 1. 通用返回结构
- `Result<T>` / `R<T>`
- 分页请求、分页响应
- 统一错误响应格式

### 2. 基础异常体系
- `BusinessException`
- `ErrorCode` 或 `ErrorCodeEnum`
- `GlobalExceptionHandler`

### 3. 通用常量/枚举
- 响应码
- 状态码
- 通用 header 名
- 公共正则

### 4. 基础工具类
- 日期时间格式化
- JSON 工具
- 字符串判空/脱敏
- 文件名处理
- ID 生成辅助

### 5. 通用配置
- Jackson 配置
- RedisTemplate 配置
- 虚拟线程配置
- OpenAPI/Swagger 基础配置
- 全局跨域配置（如果确实全项目统一）

### 6. 基础实体 / 基础字段抽象
- `BaseEntity`
- 审计字段：`createTime/updateTime`
- 逻辑删除字段（根据需要）

### 7. 通用 DTO / VO
- PageRequest / PageResponse
- 登录上下文对象
- 通用消息体

## 不适合放进 common 的内容

### 1. 某个业务服务独有的逻辑
- `UserService`
- `DocumentService`
- `KnowledgeBaseService`

### 2. 重业务语义的 DTO
- 例如只给 `user-service` 用的注册请求 `RegisterRequest`
- 除非它是"跨服务调用 DTO"

### 3. 具体数据库 Mapper
- Mapper 属于具体服务的数据访问层，不属于公共模块

### 4. 某个服务专属配置
- 例如只给 chat-service 用的 LLM client bean
- 更合理做法：
  - common 放接口 / 配置属性基类 / 通用配置组件
  - 具体实现留在具体服务

## 设计判断标准

> "这个东西是不是至少两个以上模块稳定共享？"

- 是：可以考虑放入 common
- 否：不要放入 common