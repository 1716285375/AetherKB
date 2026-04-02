# Result 统一返回结果

## 1. 功能说明

`Result` 类是 Common 模块提供的统一返回结果封装类，用于标准化 API 接口的响应格式。它封装了响应码、响应消息、响应数据、时间戳和请求 ID 等信息，使 API 响应更加规范和一致。

## 2. 核心代码

```java
package com.aetherkb.common.dto;

import com.aetherkb.common.enums.ErrorCodeEnum;
import lombok.Data;

import java.io.Serializable;
import java.time.Instant;

/**
 * 统一返回结果封装
 *
 * @param <T> 数据类型
 */
@Data
public class Result<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 响应码
     */
    private Integer code;

    /**
     * 响应消息
     */
    private String message;

    /**
     * 响应数据
     */
    private T data;

    /**
     * 时间戳
     */
    private Long timestamp;

    /**
     * 请求 ID（用于链路追踪）
     */
    private String requestId;

    public Result() {
        this.timestamp = Instant.now().toEpochMilli();
    }

    public Result(Integer code, String message, T data) {
        this();
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 成功返回（无数据）
     */
    public static <T> Result<T> success() {
        return new Result<>(200, "success", null);
    }

    /**
     * 成功返回（带数据）
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(200, "success", data);
    }

    /**
     * 成功返回（带数据和消息）
     */
    public static <T> Result<T> success(String message, T data) {
        return new Result<>(200, message, data);
    }

    /**
     * 失败返回（使用错误码枚举）
     */
    public static <T> Result<T> error(ErrorCodeEnum errorCode) {
        return new Result<>(errorCode.getCode(), errorCode.getMessage(), null);
    }

    /**
     * 失败返回（自定义错误码和消息）
     */
    public static <T> Result<T> error(Integer code, String message) {
        return new Result<>(code, message, null);
    }

    /**
     * 失败返回（使用错误码枚举，带自定义消息）
     */
    public static <T> Result<T> error(ErrorCodeEnum errorCode, String message) {
        return new Result<>(errorCode.getCode(), message, null);
    }

    /**
     * 设置请求 ID
     */
    public Result<T> requestId(String requestId) {
        this.requestId = requestId;
        return this;
    }
}
```

## 3. 字段说明

| 字段名 | 类型 | 说明 |
|--------|------|------|
| `code` | Integer | 响应码，200 表示成功，其他表示失败 |
| `message` | String | 响应消息，描述操作结果 |
| `data` | T | 响应数据，泛型类型，可存储任意类型数据 |
| `timestamp` | Long | 时间戳，响应生成的时间 |
| `requestId` | String | 请求 ID，用于链路追踪 |

## 4. 方法说明

### 4.1 构造方法

- **无参构造**：创建 Result 对象并设置时间戳
- **带参构造**：创建 Result 对象并设置响应码、消息和数据

### 4.2 静态方法

| 方法名 | 参数 | 返回值 | 说明 |
|--------|------|--------|------|
| `success()` | 无 | `Result<T>` | 成功返回，无数据 |
| `success(T data)` | data: 响应数据 | `Result<T>` | 成功返回，带数据 |
| `success(String message, T data)` | message: 响应消息<br>data: 响应数据 | `Result<T>` | 成功返回，带消息和数据 |
| `error(ErrorCodeEnum errorCode)` | errorCode: 错误码枚举 | `Result<T>` | 失败返回，使用错误码枚举 |
| `error(Integer code, String message)` | code: 错误码<br>message: 错误消息 | `Result<T>` | 失败返回，自定义错误码和消息 |
| `error(ErrorCodeEnum errorCode, String message)` | errorCode: 错误码枚举<br>message: 自定义错误消息 | `Result<T>` | 失败返回，使用错误码枚举和自定义消息 |
| `requestId(String requestId)` | requestId: 请求 ID | `Result<T>` | 设置请求 ID，支持链式调用 |

## 5. 使用示例

### 5.1 成功返回

#### 无数据成功返回

```java
@GetMapping("/health")
public Result<Void> health() {
    return Result.success();
}
```

**响应示例**：

```json
{
  "code": 200,
  "message": "success",
  "data": null,
  "timestamp": 1714567890123,
  "requestId": null
}
```

#### 带数据成功返回

```java
@GetMapping("/user/{id}")
public Result<User> getUser(@PathVariable Long id) {
    User user = userService.getUserById(id);
    return Result.success(user);
}
```

**响应示例**：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "username": "admin",
    "email": "admin@example.com"
  },
  "timestamp": 1714567890123,
  "requestId": null
}
```

#### 带消息和数据成功返回

```java
@PostMapping("/register")
public Result<User> register(@RequestBody UserRegisterDTO registerDTO) {
    User user = userService.register(registerDTO);
    return Result.success("注册成功", user);
}
```

**响应示例**：

```json
{
  "code": 200,
  "message": "注册成功",
  "data": {
    "id": 2,
    "username": "newuser",
    "email": "newuser@example.com"
  },
  "timestamp": 1714567890123,
  "requestId": null
}
```

### 5.2 失败返回

#### 使用错误码枚举返回

```java
@GetMapping("/user/{id}")
public Result<User> getUser(@PathVariable Long id) {
    User user = userService.getUserById(id);
    if (user == null) {
        return Result.error(ErrorCodeEnum.USER_NOT_FOUND);
    }
    return Result.success(user);
}
```

**响应示例**：

```json
{
  "code": 404,
  "message": "用户不存在",
  "data": null,
  "timestamp": 1714567890123,
  "requestId": null
}
```

#### 自定义错误码和消息返回

```java
@PostMapping("/login")
public Result<LoginResponse> login(@RequestBody LoginDTO loginDTO) {
    if (StringUtils.isBlank(loginDTO.getUsername()) || StringUtils.isBlank(loginDTO.getPassword())) {
        return Result.error(400, "用户名或密码不能为空");
    }
    // 登录逻辑
    return Result.success(loginResponse);
}
```

**响应示例**：

```json
{
  "code": 400,
  "message": "用户名或密码不能为空",
  "data": null,
  "timestamp": 1714567890123,
  "requestId": null
}
```

#### 使用错误码枚举和自定义消息返回

```java
@PutMapping("/user/{id}")
public Result<User> updateUser(@PathVariable Long id, @RequestBody UserUpdateDTO updateDTO) {
    if (!userService.existsById(id)) {
        return Result.error(ErrorCodeEnum.USER_NOT_FOUND, "要更新的用户不存在");
    }
    User updatedUser = userService.updateUser(id, updateDTO);
    return Result.success(updatedUser);
}
```

**响应示例**：

```json
{
  "code": 404,
  "message": "要更新的用户不存在",
  "data": null,
  "timestamp": 1714567890123,
  "requestId": null
}
```

### 5.3 设置请求 ID

```java
@GetMapping("/user/{id}")
public Result<User> getUser(@PathVariable Long id, HttpServletRequest request) {
    String requestId = request.getHeader("X-Request-Id");
    User user = userService.getUserById(id);
    return Result.success(user).requestId(requestId);
}
```

**响应示例**：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "username": "admin",
    "email": "admin@example.com"
  },
  "timestamp": 1714567890123,
  "requestId": "123e4567-e89b-12d3-a456-426614174000"
}
```

## 6. 最佳实践

1. **统一使用**：所有 API 接口都应使用 Result 类作为返回类型
2. **规范错误码**：使用 ErrorCodeEnum 定义的错误码，保持错误码的一致性
3. **合理设置消息**：成功消息简洁明了，错误消息详细准确
4. **数据封装**：将业务数据封装到 data 字段，保持响应结构清晰
5. **请求 ID**：在需要链路追踪的场景下，设置 requestId 字段

## 7. 代码优化建议

1. **增加更多静态方法**：可以增加更多便捷的静态方法，如 `success(String message)` 等
2. **支持链式调用**：可以考虑让所有方法都支持链式调用
3. **增加泛型推断**：可以使用方法引用和泛型推断，简化代码
4. **添加响应时间**：可以考虑添加响应处理时间字段

## 8. 总结

Result 类是一个设计良好的统一返回结果封装类，它提供了简洁明了的 API，支持成功和失败场景的处理，使 API 响应更加规范和一致。通过合理使用 Result 类，可以提高代码的可读性和可维护性，为前端和其他服务提供统一的接口响应格式。