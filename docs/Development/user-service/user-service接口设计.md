# user-service 接口设计

## 1. 认证接口

### 注册
- **URL**: `/api/user/register`
- **Method**: POST
- **请求体**: `RegisterRequest`
- **响应**: `Result<UserVO>`

**请求示例**：
```json
{
  "username": "testuser",
  "password": "password123",
  "nickname": "测试用户",
  "email": "test@example.com",
  "phone": "13800138000"
}
```

**响应示例**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "username": "testuser",
    "nickname": "测试用户",
    "email": "test@example.com",
    "phone": "13800138000",
    "status": 1,
    "createTime": "2026-04-01T12:00:00"
  }
}
```

### 登录
- **URL**: `/api/user/login`
- **Method**: POST
- **请求体**: `LoginRequest`
- **响应**: `Result<LoginVO>`

**请求示例**：
```json
{
  "username": "testuser",
  "password": "password123"
}
```

**响应示例**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
    "user": {
      "id": 1,
      "username": "testuser",
      "nickname": "测试用户",
      "email": "test@example.com",
      "phone": "13800138000",
      "status": 1,
      "createTime": "2026-04-01T12:00:00"
    }
  }
}
```

### 刷新令牌
- **URL**: `/api/user/refresh`
- **Method**: POST
- **请求体**: `RefreshTokenRequest`
- **响应**: `Result<LoginVO>`

**请求示例**：
```json
{
  "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
}
```

**响应示例**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "refreshToken": "eyJhbGciOiJIUzI1NiJ9...",
    "user": {
      "id": 1,
      "username": "testuser",
      "nickname": "测试用户",
      "email": "test@example.com",
      "phone": "13800138000",
      "status": 1,
      "createTime": "2026-04-01T12:00:00"
    }
  }
}
```

### 登出
- **URL**: `/api/user/logout`
- **Method**: POST
- **响应**: `Result<Void>`

**响应示例**：
```json
{
  "code": 200,
  "message": "success",
  "data": null
}
```

## 2. 用户管理接口

### 获取当前用户信息
- **URL**: `/api/user/info`
- **Method**: GET
- **响应**: `Result<UserVO>`

**响应示例**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "username": "testuser",
    "nickname": "测试用户",
    "email": "test@example.com",
    "phone": "13800138000",
    "status": 1,
    "createTime": "2026-04-01T12:00:00"
  }
}
```

### 更新用户信息
- **URL**: `/api/user/update`
- **Method**: PUT
- **请求体**: `UserUpdateRequest`
- **响应**: `Result<UserVO>`

**请求示例**：
```json
{
  "nickname": "更新后的昵称",
  "email": "updated@example.com",
  "phone": "13900139000"
}
```

**响应示例**：
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "username": "testuser",
    "nickname": "更新后的昵称",
    "email": "updated@example.com",
    "phone": "13900139000",
    "status": 1,
    "createTime": "2026-04-01T12:00:00"
  }
}
```

### 重置密码
- **URL**: `/api/user/reset-password`
- **Method**: POST
- **请求体**: `ResetPasswordRequest`
- **响应**: `Result<Void>`

**请求示例**：
```json
{
  "oldPassword": "password123",
  "newPassword": "newpassword123"
}
```

**响应示例**：
```json
{
  "code": 200,
  "message": "密码重置成功",
  "data": null
}
```

## 3. 角色管理接口

### 获取角色列表
- **URL**: `/api/role/list`
- **Method**: GET
- **响应**: `Result<List<RoleVO>>`

### 创建角色
- **URL**: `/api/role/create`
- **Method**: POST
- **请求体**: `RoleCreateRequest`
- **响应**: `Result<RoleVO>`

### 分配用户角色
- **URL**: `/api/role/assign`
- **Method**: POST
- **请求体**: `UserRoleAssignRequest`
- **响应**: `Result<Void>`