# common模块初版实现清单 (v0.1 - 已完成)

## 已实现的 common v0.1 清单

```text
common
├─ config
│  ├─ JacksonConfig          # [已实现] JSON 序列化配置
│  └─ RedisConfig            # [已实现] Redis 配置（使用 Spring Data Redis 4.0+ 推荐方案）
├─ constant
│  ├─ HttpHeaderConstants    # [已实现] HTTP 头常量
│  ├─ SecurityConstants      # [已实现] 安全相关常量
│  └─ CommonConstants        # [已实现] 通用常量
├─ dto
│  ├─ Result.java            # [已实现] 统一返回结构
│  ├─ PageRequest.java       # [已实现] 分页请求参数
│  └─ PageResponse.java      # [已实现] 分页响应结果
├─ entity
│  └─ BaseEntity.java        # [已实现] 基础实体类
├─ enums
│  ├─ ErrorCodeEnum.java     # [已实现] 错误码枚举
│  ├─ DocumentStatusEnum.java # [已实现] 文档状态枚举
│  └─ TaskStatusEnum.java    # [已实现] 任务状态枚举
├─ exception
│  ├─ BusinessException.java # [已实现] 业务异常
│  └─ GlobalExceptionHandler.java # [已实现] 全局异常处理器
└─ utils
   ├─ JsonUtils.java         # [已实现] JSON 工具
   ├─ DateTimeUtils.java     # [已实现] 日期时间工具
   └─ FileUtils.java         # [已实现] 文件工具
```

## 实现说明

### 第 1 步：搭建目录结构

先把这些目录建出来：
- config
- constant
- dto
- entity
- enums
- exception
- utils
- validator

### 第 2 步：实现最小可用的 6 个核心类

先不要贪多，先写：
1. `Result<T>`：统一返回结构
2. `ErrorCode` 或 `ErrorCodeEnum`：错误码体系
3. `BusinessException`：业务异常
4. `GlobalExceptionHandler`：全局异常处理器
5. `PageRequest`：分页请求参数
6. `BaseEntity`：基础实体类

这 6 个类一落地，后面所有服务都能开工。

### 第 3 步：补充基础配置

优先补：
- `JacksonConfig`：JSON 序列化配置
- `RedisConfig`：Redis 配置

然后再考虑：
- `VirtualThreadConfig`：虚拟线程配置
- `OpenApiConfig`：API 文档配置

### 第 4 步：按业务推进补充实体

- 先做 user-service，就补：
  - `User`
  - `Role`
  - `UserRole`
  - 登录相关 DTO

- 做 knowledge-service 再补：
  - `KnowledgeBase`
  - `Document`
  - `KnowledgeChunk`

- 做 chat-service 再补：
  - `Conversation`
  - `Message`

- 做 task-service 再补：
  - `AsyncTask`

### 第 5 步：逐步扩展工具类

根据业务需求，逐步添加：
- `SecurityUtils`：安全相关工具
- `BeanCopyUtils`：对象复制工具
- `IdUtils`：ID 生成工具
- `MaskUtils`：数据脱敏工具

## 实现要点

### Result<T> 实现要点

- 包含 code、message、data、timestamp、requestId 字段
- 提供静态方法：success()、success(data)、error(code, message)
- 确保序列化格式统一

### ErrorCodeEnum 实现要点

- 使用枚举类型，包含 code 和 message 字段
- 按业务领域分类错误码
- 提供根据 code 获取枚举的方法

### BusinessException 实现要点

- 继承 RuntimeException
- 包含 code 和 message 字段
- 提供多个构造方法

### GlobalExceptionHandler 实现要点

- 使用 @RestControllerAdvice 注解
- 分别处理 BusinessException、参数校验异常、系统异常
- 确保异常信息安全，不泄露内部细节

### PageRequest 实现要点

- 包含 page、size、keyword 字段
- 添加校验：page >= 1，size <= 100
- 提供默认值

### BaseEntity 实现要点

- 包含 id、createTime、updateTime 字段
- 考虑使用 @Data 注解（Lombok）
- 不强制所有实体都继承

### 配置类实现要点

- 使用 @Configuration 注解
- 提供合理的默认配置
- 考虑可覆盖性

## 验收标准

common 模块写得好的标志，不是"功能很多"，而是：
- 后面的模块写起来明显更顺
- 风格更统一
- 重复代码明显减少
- 没有把 common 搞成大垃圾堆

## 后续扩展

随着项目的发展，common 模块可以扩展以下功能：

1. **缓存管理**：添加 Redis 缓存工具类
2. **消息队列**：添加消息队列相关的工具类
3. **分布式锁**：添加分布式锁实现
4. **安全框架**：添加安全相关的工具类和配置
5. **国际化**：添加国际化支持

通过不断完善 common 模块，可以提高项目的开发效率和代码质量，为整个项目提供坚实的基础支撑。