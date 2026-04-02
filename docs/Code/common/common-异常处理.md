# 异常处理

## 1. 功能说明

Common 模块提供了完整的异常处理机制，包括业务异常（`BusinessException`）和全局异常处理器（`GlobalExceptionHandler`）。这些类用于标准化异常处理流程，统一错误响应格式，提高系统的可维护性和用户体验。

## 2. 核心代码

### 2.1 BusinessException 业务异常

```java
package com.aetherkb.common.exception;

import com.aetherkb.common.enums.ErrorCodeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 业务异常
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class BusinessException extends RuntimeException {

    /**
     * 错误码
     */
    private Integer code;

    /**
     * 错误消息
     */
    private String message;

    /**
     * 构造方法
     */
    public BusinessException(Integer code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }

    /**
     * 构造方法（使用错误码枚举）
     */
    public BusinessException(ErrorCodeEnum errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
        this.message = errorCode.getMessage();
    }

    /**
     * 构造方法（使用错误码枚举和自定义消息）
     */
    public BusinessException(ErrorCodeEnum errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
        this.message = message;
    }
}
```

### 2.2 GlobalExceptionHandler 全局异常处理器

```java
package com.aetherkb.common.exception;

import com.aetherkb.common.dto.Result;
import com.aetherkb.common.enums.ErrorCodeEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.stream.Collectors;

/**
 * 全局异常处理
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常
     */
    @ExceptionHandler(BusinessException.class)
    public Result<?> handleBusinessException(BusinessException e) {
        log.error("BusinessException: {}", e.getMessage(), e);
        return Result.error(e.getCode(), e.getMessage());
    }

    /**
     * 处理参数验证异常
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<?> handleMethodArgumentNotValidException(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));
        log.error("MethodArgumentNotValidException: {}", message, e);
        return Result.error(ErrorCodeEnum.PARAM_ERROR, message);
    }

    /**
     * 处理其他异常
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<?> handleException(Exception e) {
        log.error("Exception: {}", e.getMessage(), e);
        return Result.error(ErrorCodeEnum.SYSTEM_ERROR);
    }
}
```

### 2.3 ErrorCodeEnum 错误码枚举

```java
package com.aetherkb.common.enums;

import lombok.Getter;

/**
 * 错误码枚举
 */
@Getter
public enum ErrorCodeEnum {

    // 系统错误
    SYSTEM_ERROR(500, "系统内部错误"),
    SERVICE_UNAVAILABLE(503, "服务不可用"),
    
    // 参数错误
    PARAM_ERROR(400, "参数错误"),
    PARAM_EMPTY(400, "参数为空"),
    
    // 认证错误
    UNAUTHORIZED(401, "未授权"),
    TOKEN_EXPIRED(401, "令牌过期"),
    TOKEN_INVALID(401, "令牌无效"),
    
    // 权限错误
    FORBIDDEN(403, "禁止访问"),
    
    // 资源错误
    NOT_FOUND(404, "资源不存在"),
    USER_NOT_FOUND(404, "用户不存在"),
    
    // 业务错误
    BUSINESS_ERROR(409, "业务错误"),
    USER_EXIST(409, "用户已存在"),
    PASSWORD_ERROR(409, "密码错误"),
    ;

    /**
     * 错误码
     */
    private final Integer code;

    /**
     * 错误消息
     */
    private final String message;

    ErrorCodeEnum(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
```

## 3. 异常处理流程

1. **业务异常抛出**：在业务逻辑中，当遇到业务规则违反或其他业务异常情况时，抛出 `BusinessException`
2. **全局异常捕获**：`GlobalExceptionHandler` 捕获所有异常，包括 `BusinessException`、参数验证异常和其他系统异常
3. **统一响应格式**：将异常转换为标准的 `Result` 对象，返回给客户端
4. **日志记录**：记录异常信息，便于问题排查

## 4. 使用示例

### 4.1 抛出业务异常

#### 基本用法

```java
@Service
public class UserService {

    public User getUserById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND);
        }
        return user;
    }
}
```

#### 自定义错误消息

```java
@Service
public class UserService {

    public void updateUser(Long id, UserUpdateDTO updateDTO) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND, "要更新的用户不存在");
        }
        // 更新逻辑
    }
}
```

#### 自定义错误码和消息

```java
@Service
public class UserService {

    public void login(LoginDTO loginDTO) {
        User user = userMapper.selectByUsername(loginDTO.getUsername());
        if (user == null) {
            throw new BusinessException(404, "用户名不存在");
        }
        if (!passwordEncoder.matches(loginDTO.getPassword(), user.getPassword())) {
            throw new BusinessException(401, "密码错误");
        }
        // 登录逻辑
    }
}
```

### 4.2 异常响应示例

#### 业务异常响应

```json
{
  "code": 404,
  "message": "用户不存在",
  "data": null,
  "timestamp": 1714567890123,
  "requestId": null
}
```

#### 参数验证异常响应

```json
{
  "code": 400,
  "message": "用户名不能为空, 密码长度不能小于6位",
  "data": null,
  "timestamp": 1714567890123,
  "requestId": null
}
```

#### 系统异常响应

```json
{
  "code": 500,
  "message": "系统内部错误",
  "data": null,
  "timestamp": 1714567890123,
  "requestId": null
}
```

## 5. 最佳实践

1. **合理使用异常**：只在真正的异常情况下抛出异常，不要用异常控制业务流程
2. **使用错误码枚举**：优先使用 `ErrorCodeEnum` 中定义的错误码，保持错误码的一致性
3. **详细的错误消息**：错误消息应该清晰明了，便于前端展示和问题排查
4. **日志记录**：在抛出异常时，可以添加适当的日志记录，便于问题排查
5. **参数验证**：使用 Spring Validation 进行参数验证，减少手动的参数检查

## 6. 代码优化建议

1. **扩展错误码**：根据业务需求，扩展 `ErrorCodeEnum` 中的错误码
2. **增加异常类型**：根据业务需求，增加更多类型的业务异常
3. **完善异常信息**：在异常中添加更多上下文信息，便于问题排查
4. **统一异常处理**：所有控制器都应该使用全局异常处理器，避免在控制器中捕获异常
5. **添加异常监控**：可以考虑添加异常监控机制，及时发现和处理异常

## 7. 总结

Common 模块提供的异常处理机制为系统提供了统一的异常处理流程和响应格式。通过使用 `BusinessException` 和 `GlobalExceptionHandler`，可以使异常处理更加规范和一致，提高系统的可维护性和用户体验。同时，`ErrorCodeEnum` 为系统提供了统一的错误码体系，使错误处理更加标准化。

合理使用异常处理机制，可以：
- 提高代码的可读性和可维护性
- 统一错误响应格式，便于前端处理
- 减少重复的异常处理代码
- 提高系统的稳定性和可靠性