# 实现基础 user-service 模块

## 模块概述

user-service 是 AetherKB 项目的用户服务模块，负责用户认证、授权和用户信息管理，是整个系统的身份入口。该模块需要实现用户注册、登录、令牌管理、用户信息管理等核心功能。

## 实现步骤

### 阶段 1：项目初始化

1. **创建项目结构**
   - 创建 user-service 模块目录结构
   - 配置 pom.xml 依赖
   - 创建 application.yml 配置文件

2. **配置依赖**
   - Spring Boot Web
   - Spring Security
   - MyBatis-Plus
   - Redis
   - JWT
   - MySQL Connector

### 阶段 2：核心实体和数据访问

3. **实现实体类**
   - User 实体
   - Role 实体
   - UserRole 实体

4. **实现 Mapper 接口**
   - UserMapper
   - RoleMapper
   - UserRoleMapper

5. **创建数据库表**
   - sys_user 表
   - sys_role 表
   - sys_user_role 表

### 阶段 3：核心功能实现

6. **实现工具类**
   - JwtUtils：JWT 令牌生成和解析
   - PasswordUtils：密码加密和验证

7. **实现服务层**
   - UserService：用户相关业务逻辑
   - TokenService：令牌相关业务逻辑

8. **实现控制器**
   - UserController：处理用户相关请求

9. **配置安全**
   - SecurityConfig：Spring Security 配置
   - JwtAuthenticationFilter：JWT 认证过滤器

### 阶段 4：功能测试

10. **测试核心接口**
    - 注册接口
    - 登录接口
    - 刷新令牌接口
    - 获取用户信息接口
    - 更新用户信息接口

11. **集成测试**
    - 与 common 模块集成
    - 与 Redis 集成
    - 与数据库集成

### 阶段 5：网关集成

12. **配置网关路由**
    - 在 api-gateway 中配置 user-service 路由

13. **实现网关认证**
    - 配置网关认证过滤器
    - 实现令牌验证和用户信息透传

## 具体任务

### 任务 1：创建项目结构

- [ ] 创建 user-service 目录
- [ ] 创建 src/main/java/com/aetherkb/user 目录结构
- [ ] 创建 src/main/resources 目录
- [ ] 创建 src/main/resources/mapper 目录
- [ ] 配置 pom.xml 文件
- [ ] 配置 application.yml 文件

### 任务 2：实现实体类

- [ ] 创建 User 实体类
- [ ] 创建 Role 实体类
- [ ] 创建 UserRole 实体类

### 任务 3：实现 Mapper 接口

- [ ] 创建 UserMapper 接口
- [ ] 创建 RoleMapper 接口
- [ ] 创建 UserRoleMapper 接口
- [ ] 创建对应的 XML 映射文件

### 任务 4：实现工具类

- [ ] 创建 JwtUtils 工具类
- [ ] 创建 PasswordUtils 工具类

### 任务 5：实现服务层

- [ ] 创建 UserService 接口
- [ ] 创建 UserServiceImpl 实现类
- [ ] 创建 TokenService 接口
- [ ] 创建 TokenServiceImpl 实现类

### 任务 6：实现控制器

- [ ] 创建 UserController 控制器
- [ ] 实现注册接口
- [ ] 实现登录接口
- [ ] 实现刷新令牌接口
- [ ] 实现登出接口
- [ ] 实现获取用户信息接口
- [ ] 实现更新用户信息接口

### 任务 7：配置安全

- [ ] 创建 SecurityConfig 配置类
- [ ] 创建 JwtAuthenticationFilter 过滤器
- [ ] 配置 Spring Security 规则

### 任务 8：数据库配置

- [ ] 创建数据库表结构
- [ ] 配置数据库连接
- [ ] 初始化基础数据（如默认角色）

### 任务 9：测试验证

- [ ] 测试注册功能
- [ ] 测试登录功能
- [ ] 测试刷新令牌功能
- [ ] 测试获取用户信息功能
- [ ] 测试更新用户信息功能
- [ ] 测试登出功能
- [ ] 测试令牌验证功能

### 任务 10：网关集成

- [ ] 配置 api-gateway 路由
- [ ] 实现网关认证过滤器
- [ ] 测试网关集成

## 技术要点

1. **密码安全**
   - 使用 BCrypt 加密存储密码
   - 密码强度验证

2. **令牌管理**
   - 使用 JWT 生成无状态令牌
   - 实现 access token 和 refresh token
   - 使用 Redis 存储令牌和黑名单

3. **异常处理**
   - 使用 common 模块的统一异常处理
   - 定义业务异常和错误码

4. **数据验证**
   - 请求参数验证
   - 业务逻辑验证

5. **性能优化**
   - 使用 Redis 缓存用户信息
   - 优化数据库查询

## 验收标准

1. **功能验收**
   - 注册功能正常
   - 登录功能正常
   - 刷新令牌功能正常
   - 获取用户信息功能正常
   - 更新用户信息功能正常
   - 登出功能正常

2. **安全验收**
   - 密码加密存储
   - 令牌验证有效
   - 未授权访问被拒绝
   - 权限控制有效

3. **集成验收**
   - 与 common 模块集成正常
   - 与 Redis 集成正常
   - 与数据库集成正常
   - 与 api-gateway 集成正常

4. **代码质量**
   - 代码结构清晰
   - 命名规范
   - 注释完整
   - 无重复代码

## 时间估计

| 阶段 | 任务 | 时间估计（小时） |
|------|------|------------------|
| 阶段 1 | 项目初始化 | 2 |
| 阶段 2 | 核心实体和数据访问 | 4 |
| 阶段 3 | 核心功能实现 | 8 |
| 阶段 4 | 功能测试 | 4 |
| 阶段 5 | 网关集成 | 2 |
| **总计** | | **20** |

## 依赖关系

- **前置依赖**：common 模块
- **后续依赖**：api-gateway、knowledge-service、chat-service 等所有需要用户认证的模块

## 参考文档

- [user-service 设计指南](../Development/user-service/user-service设计指南.md)
- [user-service 实现步骤](../Development/user-service/user-service实现步骤.md)
- [common 模块设计指南](../Development/common/common模块设计指南.md)
- [数据库设计](../../05-数据库设计.md)

## 注意事项

1. **安全性**：确保密码加密存储，令牌安全管理
2. **可扩展性**：设计时考虑后续功能扩展，如角色权限管理
3. **性能**：合理使用缓存，优化数据库查询
4. **可测试性**：编写单元测试和集成测试
5. **代码质量**：遵循项目代码规范，保持代码整洁

通过完成以上任务，可以实现一个功能完整、安全可靠的 user-service 模块，为整个 AetherKB 项目提供用户认证和授权服务。