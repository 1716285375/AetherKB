# user-service 设计指南

## 模块定位

user-service 是 AetherKB 项目的用户服务模块，负责用户认证、授权和用户信息管理，是整个系统的身份入口。

## 核心功能

### 1. 用户认证
- 注册：创建新用户
- 登录：验证用户身份并颁发令牌
- 刷新令牌：更新访问令牌
- 登出：使令牌失效

### 2. 用户管理
- 获取用户信息：查询当前用户详情
- 更新用户信息：修改用户资料
- 重置密码：修改用户密码

### 3. 角色与权限
- 角色管理：创建、修改、删除角色
- 用户角色分配：为用户分配角色
- 权限管理：定义和管理权限
- 角色权限分配：为角色分配权限

## 技术栈

- **框架**：Spring Boot 4.0.5
- **安全**：Spring Security、JWT
- **数据访问**：MyBatis-Plus
- **缓存**：Redis
- **数据库**：MySQL
- **工具**：Lombok、MapStruct

## 架构设计

### 分层架构

```
user-service
├── controller/     # 控制器层，处理 HTTP 请求
├── service/        # 服务层，实现业务逻辑
├── mapper/         # 数据访问层，操作数据库
├── dto/            # 数据传输对象
├── entity/         # 实体类
├── vo/             # 视图对象
├── config/         # 配置类
├── utils/          # 工具类
└── exception/      # 异常处理
```

### 核心流程

#### 登录流程
1. 接收登录请求（用户名/密码）
2. 验证用户凭据
3. 生成 JWT 令牌（access token 和 refresh token）
4. 将令牌存储到 Redis
5. 返回令牌给客户端

#### 认证流程
1. 客户端携带 JWT 令牌请求接口
2. Spring Security 拦截请求
3. 验证令牌有效性
4. 解析用户信息
5. 授权访问

## 数据库设计

### 核心表结构

#### `sys_user` 表
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 用户ID |
| `username` | `VARCHAR(50)` | 用户名 |
| `password` | `VARCHAR(100)` | 密码（加密存储） |
| `nickname` | `VARCHAR(50)` | 昵称 |
| `email` | `VARCHAR(100)` | 邮箱 |
| `phone` | `VARCHAR(20)` | 手机号 |
| `status` | `INT` | 状态（0-禁用，1-启用） |
| `create_time` | `DATETIME` | 创建时间 |
| `update_time` | `DATETIME` | 更新时间 |
| `deleted` | `INT` | 逻辑删除（0-未删除，1-已删除） |

#### `sys_role` 表
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 角色ID |
| `role_name` | `VARCHAR(50)` | 角色名称 |
| `role_code` | `VARCHAR(50)` | 角色编码 |
| `description` | `VARCHAR(200)` | 角色描述 |
| `create_time` | `DATETIME` | 创建时间 |
| `update_time` | `DATETIME` | 更新时间 |
| `deleted` | `INT` | 逻辑删除（0-未删除，1-已删除） |

#### `sys_user_role` 表
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 主键ID |
| `user_id` | `BIGINT` | 用户ID |
| `role_id` | `BIGINT` | 角色ID |
| `create_time` | `DATETIME` | 创建时间 |

#### `sys_permission` 表（可选）
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 权限ID |
| `permission_name` | `VARCHAR(50)` | 权限名称 |
| `permission_code` | `VARCHAR(50)` | 权限编码 |
| `description` | `VARCHAR(200)` | 权限描述 |
| `create_time` | `DATETIME` | 创建时间 |
| `update_time` | `DATETIME` | 更新时间 |
| `deleted` | `INT` | 逻辑删除（0-未删除，1-已删除） |

#### `sys_role_permission` 表（可选）
| 字段名 | 数据类型 | 描述 |
|--------|----------|------|
| `id` | `BIGINT` | 主键ID |
| `role_id` | `BIGINT` | 角色ID |
| `permission_id` | `BIGINT` | 权限ID |
| `create_time` | `DATETIME` | 创建时间 |

## 核心类设计

### 1. 实体类

#### User
- 对应 `sys_user` 表
- 包含用户基本信息
- 继承 `BaseEntity`

#### Role
- 对应 `sys_role` 表
- 包含角色基本信息
- 继承 `BaseEntity`

#### UserRole
- 对应 `sys_user_role` 表
- 记录用户与角色的关联关系

### 2. DTO 类

#### LoginRequest
- 登录请求参数
- 包含用户名和密码

#### RegisterRequest
- 注册请求参数
- 包含用户名、密码、邮箱等信息

#### RefreshTokenRequest
- 刷新令牌请求参数
- 包含 refresh token

#### UserUpdateRequest
- 更新用户信息请求参数
- 包含需要更新的用户字段

### 3. VO 类

#### UserVO
- 用户信息视图对象
- 包含用户基本信息，不包含敏感字段

#### LoginVO
- 登录响应对象
- 包含 access token、refresh token 和用户信息

### 4. 服务类

#### UserService
- 处理用户相关业务逻辑
- 包括用户注册、登录、信息更新等

#### TokenService
- 处理令牌相关业务逻辑
- 包括令牌生成、验证、刷新等

#### RoleService
- 处理角色相关业务逻辑
- 包括角色管理、用户角色分配等

### 5. 工具类

#### JwtUtils
- JWT 令牌生成和解析

#### PasswordUtils
- 密码加密和验证

### 6. 配置类

#### SecurityConfig
- Spring Security 配置
- 定义安全规则和过滤器

#### RedisConfig
- Redis 配置（继承自 common 模块）

## 接口设计

### 1. 认证接口

#### 注册
- **URL**: `/api/user/register`
- **Method**: POST
- **请求体**: `RegisterRequest`
- **响应**: `Result<UserVO>`

#### 登录
- **URL**: `/api/user/login`
- **Method**: POST
- **请求体**: `LoginRequest`
- **响应**: `Result<LoginVO>`

#### 刷新令牌
- **URL**: `/api/user/refresh`
- **Method**: POST
- **请求体**: `RefreshTokenRequest`
- **响应**: `Result<LoginVO>`

#### 登出
- **URL**: `/api/user/logout`
- **Method**: POST
- **响应**: `Result<Void>`

### 2. 用户管理接口

#### 获取当前用户信息
- **URL**: `/api/user/info`
- **Method**: GET
- **响应**: `Result<UserVO>`

#### 更新用户信息
- **URL**: `/api/user/update`
- **Method**: PUT
- **请求体**: `UserUpdateRequest`
- **响应**: `Result<UserVO>`

#### 重置密码
- **URL**: `/api/user/reset-password`
- **Method**: POST
- **请求体**: `ResetPasswordRequest`
- **响应**: `Result<Void>`

### 3. 角色管理接口

#### 获取角色列表
- **URL**: `/api/role/list`
- **Method**: GET
- **响应**: `Result<List<RoleVO>>`

#### 创建角色
- **URL**: `/api/role/create`
- **Method**: POST
- **请求体**: `RoleCreateRequest`
- **响应**: `Result<RoleVO>`

#### 分配用户角色
- **URL**: `/api/role/assign`
- **Method**: POST
- **请求体**: `UserRoleAssignRequest`
- **响应**: `Result<Void>`

## 安全设计

### 1. 密码安全
- 使用 BCrypt 加密存储密码
- 密码强度验证
- 密码重置机制

### 2. 令牌安全
- 使用 JWT 进行无状态认证
- 令牌有效期管理（access token 短期，refresh token 长期）
- Redis 存储令牌，支持令牌黑名单
- 令牌泄露处理

### 3. 权限控制
- 基于角色的访问控制（RBAC）
- 细粒度权限管理
- 接口级权限控制

## 集成设计

### 1. 与 common 模块集成
- 使用 common 中的统一返回结构 `Result`
- 使用 common 中的异常处理机制
- 使用 common 中的工具类
- 使用 common 中的配置类

### 2. 与 api-gateway 集成
- 网关白名单：登录、注册接口不需要认证
- 令牌传递：网关验证令牌后透传用户信息
- 权限同步：网关与 user-service 共享权限信息

### 3. 与其他服务集成
- 提供用户信息查询接口
- 支持其他服务的用户身份验证
- 统一用户ID格式

## 最佳实践

1. **分层设计**：严格遵循 Controller/Service/Mapper 分层
2. **DTO/VO 分离**：使用 DTO 接收请求，使用 VO 返回响应
3. **异常处理**：统一使用 `BusinessException` 处理业务异常
4. **密码安全**：使用 BCrypt 加密，不存储明文密码
5. **令牌管理**：合理设置令牌有效期，使用 Redis 管理令牌
6. **权限控制**：基于角色的访问控制，细粒度权限管理
7. **日志记录**：关键操作记录日志，便于审计和排查问题
8. **性能优化**：合理使用缓存，减少数据库查询

## 后续扩展

1. **多因素认证**：支持短信验证码、邮箱验证码等
2. **社交登录**：支持微信、QQ、GitHub 等第三方登录
3. **用户组管理**：支持用户分组，简化权限管理
4. **审计日志**：记录用户操作日志，便于安全审计
5. **单点登录**：支持多系统单点登录

通过合理的设计和实现，user-service 可以为整个 AetherKB 项目提供安全、可靠的用户认证和授权服务，为后续的业务模块奠定基础。