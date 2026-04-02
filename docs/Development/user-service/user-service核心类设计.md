# user-service 核心类设计

## 1. 实体类

### User
- 对应 `sys_user` 表
- 包含用户基本信息
- 继承 `BaseEntity`

```java
@Data
@EqualsAndHashCode(callSuper = true)
public class User extends BaseEntity {
    private String username;
    private String password;
    private String nickname;
    private String email;
    private String phone;
    private Integer status;
}
```

### Role
- 对应 `sys_role` 表
- 包含角色基本信息
- 继承 `BaseEntity`

```java
@Data
@EqualsAndHashCode(callSuper = true)
public class Role extends BaseEntity {
    private String roleName;
    private String roleCode;
    private String description;
}
```

### UserRole
- 对应 `sys_user_role` 表
- 记录用户与角色的关联关系

```java
@Data
@EqualsAndHashCode(callSuper = true)
public class UserRole extends BaseEntity {
    private Long userId;
    private Long roleId;
}
```

## 2. DTO 类

### LoginRequest
- 登录请求参数
- 包含用户名和密码

```java
@Data
public class LoginRequest {
    private String username;
    private String password;
}
```

### RegisterRequest
- 注册请求参数
- 包含用户名、密码、邮箱等信息

```java
@Data
public class RegisterRequest {
    private String username;
    private String password;
    private String nickname;
    private String email;
    private String phone;
}
```

### RefreshTokenRequest
- 刷新令牌请求参数
- 包含 refresh token

```java
@Data
public class RefreshTokenRequest {
    private String refreshToken;
}
```

### UserUpdateRequest
- 更新用户信息请求参数
- 包含需要更新的用户字段

```java
@Data
public class UserUpdateRequest {
    private String nickname;
    private String email;
    private String phone;
}
```

## 3. VO 类

### UserVO
- 用户信息视图对象
- 包含用户基本信息，不包含敏感字段

```java
@Data
public class UserVO {
    private Long id;
    private String username;
    private String nickname;
    private String email;
    private String phone;
    private Integer status;
    private String createTime;
}
```

### LoginVO
- 登录响应对象
- 包含 access token、refresh token 和用户信息

```java
@Data
public class LoginVO {
    private String accessToken;
    private String refreshToken;
    private UserVO user;
}
```

## 4. 服务类

### UserService
- 处理用户相关业务逻辑
- 包括用户注册、登录、信息更新等

```java
public interface UserService {
    UserVO register(RegisterRequest request);
    LoginVO login(LoginRequest request);
    UserVO getCurrentUser(Long userId);
    UserVO updateUser(Long userId, UserUpdateRequest request);
    void resetPassword(Long userId, String oldPassword, String newPassword);
    User findByUsername(String username);
}
```

### TokenService
- 处理令牌相关业务逻辑
- 包括令牌生成、验证、刷新等

```java
public interface TokenService {
    LoginVO refreshToken(RefreshTokenRequest request);
    void logout(String accessToken);
    boolean validateToken(String token);
    Long getUserIdFromToken(String token);
}
```

### RoleService
- 处理角色相关业务逻辑
- 包括角色管理、用户角色分配等

## 5. 工具类

### JwtUtils
- JWT 令牌生成和解析

### PasswordUtils
- 密码加密和验证

## 6. 配置类

### SecurityConfig
- Spring Security 配置
- 定义安全规则和过滤器

### JwtAuthenticationFilter
- JWT 认证过滤器
- 验证令牌并设置认证信息