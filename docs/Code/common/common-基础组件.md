# 基础组件

## 1. 功能说明

Common 模块提供了一些基础组件，包括：

- **BaseEntity**：基础实体类，为所有实体类提供通用字段
- **常量类**：包含项目中使用的各种常量定义
- **枚举类**：包含项目中使用的各种枚举定义

这些基础组件为项目提供了统一的基础结构和常量定义，使代码更加规范和一致。

## 2. BaseEntity 基础实体类

### 2.1 核心代码

```java
package com.aetherkb.common.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 基础实体类
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
public class BaseEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 ID
     */
    private Long id;

    /**
     * 创建时间
     */
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;

    /**
     * 逻辑删除标记
     */
    private Integer deleted;

    /**
     * 创建人
     */
    private Long createdBy;

    /**
     * 更新人
     */
    private Long updatedBy;
}
```

### 2.2 字段说明

| 字段名 | 类型 | 说明 |
|--------|------|------|
| `id` | Long | 主键 ID |
| `createdAt` | LocalDateTime | 创建时间 |
| `updatedAt` | LocalDateTime | 更新时间 |
| `deleted` | Integer | 逻辑删除标记，0 表示未删除，1 表示已删除 |
| `createdBy` | Long | 创建人 ID |
| `updatedBy` | Long | 更新人 ID |

### 2.3 使用示例

```java
// 继承 BaseEntity
@Data
@EqualsAndHashCode(callSuper = true)
@Accessors(chain = true)
public class User extends BaseEntity {
    private String username;
    private String password;
    private String email;
    private String phone;
    private Integer status;
}

// 使用示例
User user = new User();
user.setUsername("admin")
    .setPassword("password")
    .setEmail("admin@example.com")
    .setCreatedBy(1L)
    .setUpdatedBy(1L);

// 保存到数据库
userMapper.insert(user);
```

### 2.4 最佳实践

1. **统一继承**：所有实体类都应该继承 BaseEntity，确保字段一致性
2. **时间字段**：使用 createdAt 和 updatedAt 记录实体的创建和更新时间
3. **逻辑删除**：使用 deleted 字段实现逻辑删除，避免物理删除数据
4. **创建人和更新人**：使用 createdBy 和 updatedBy 记录操作人，便于审计
5. **链式调用**：利用 @Accessors(chain = true) 实现链式调用，代码更简洁

## 3. 常量类

### 3.1 CommonConstants 通用常量

```java
package com.aetherkb.common.constant;

/**
 * 通用常量
 */
public class CommonConstants {

    /**
     * 成功状态码
     */
    public static final Integer SUCCESS_CODE = 200;

    /**
     * 失败状态码
     */
    public static final Integer FAILURE_CODE = 500;

    /**
     * 分页默认页码
     */
    public static final Integer DEFAULT_PAGE = 1;

    /**
     * 分页默认每页大小
     */
    public static final Integer DEFAULT_PAGE_SIZE = 10;

    /**
     * 最大每页大小
     */
    public static final Integer MAX_PAGE_SIZE = 100;

    /**
     * 逻辑删除标记：未删除
     */
    public static final Integer DELETED_NO = 0;

    /**
     * 逻辑删除标记：已删除
     */
    public static final Integer DELETED_YES = 1;

    /**
     * 状态：启用
     */
    public static final Integer STATUS_ENABLED = 1;

    /**
     * 状态：禁用
     */
    public static final Integer STATUS_DISABLED = 0;

    /**
     * UTF-8 编码
     */
    public static final String UTF_8 = "UTF-8";

    /**
     * HTTP 内容类型：JSON
     */
    public static final String CONTENT_TYPE_JSON = "application/json";

    /**
     * HTTP 内容类型：表单
     */
    public static final String CONTENT_TYPE_FORM = "application/x-www-form-urlencoded";

    /**
     * 日期格式：yyyy-MM-dd
     */
    public static final String DATE_PATTERN = "yyyy-MM-dd";

    /**
     * 日期时间格式：yyyy-MM-dd HH:mm:ss
     */
    public static final String DATETIME_PATTERN = "yyyy-MM-dd HH:mm:ss";

    /**
     * 时间格式：HH:mm:ss
     */
    public static final String TIME_PATTERN = "HH:mm:ss";
}
```

### 3.2 HttpHeaderConstants HTTP 头常量

```java
package com.aetherkb.common.constant;

/**
 * HTTP 头常量
 */
public class HttpHeaderConstants {

    /**
     * 请求 ID
     */
    public static final String REQUEST_ID = "X-Request-Id";

    /**
     * 认证令牌
     */
    public static final String AUTH_TOKEN = "Authorization";

    /**
     * 内容类型
     */
    public static final String CONTENT_TYPE = "Content-Type";

    /**
     * 接受类型
     */
    public static final String ACCEPT = "Accept";

    /**
     * 用户代理
     */
    public static final String USER_AGENT = "User-Agent";

    /**
     * 来源
     */
    public static final String ORIGIN = "Origin";

    /**
     * 引用
     */
    public static final String REFERER = "Referer";

    /**
     * 跨域请求头
     */
    public static final String ACCESS_CONTROL_ALLOW_ORIGIN = "Access-Control-Allow-Origin";

    /**
     * 跨域请求方法
     */
    public static final String ACCESS_CONTROL_ALLOW_METHODS = "Access-Control-Allow-Methods";

    /**
     * 跨域请求头
     */
    public static final String ACCESS_CONTROL_ALLOW_HEADERS = "Access-Control-Allow-Headers";

    /**
     * 跨域请求凭证
     */
    public static final String ACCESS_CONTROL_ALLOW_CREDENTIALS = "Access-Control-Allow-Credentials";
}
```

### 3.3 SecurityConstants 安全常量

```java
package com.aetherkb.common.constant;

/**
 * 安全常量
 */
public class SecurityConstants {

    /**
     * JWT 令牌前缀
     */
    public static final String JWT_PREFIX = "Bearer ";

    /**
     * JWT 令牌头
     */
    public static final String JWT_HEADER = "Authorization";

    /**
     * JWT 密钥
     */
    public static final String JWT_SECRET = "aetherkb-secret-key";

    /**
     * JWT 过期时间（默认 2 小时）
     */
    public static final long JWT_EXPIRE_TIME = 2 * 60 * 60 * 1000;

    /**
     * JWT 刷新时间（默认 7 天）
     */
    public static final long JWT_REFRESH_TIME = 7 * 24 * 60 * 60 * 1000;

    /**
     * 令牌黑名单前缀
     */
    public static final String TOKEN_BLACKLIST_PREFIX = "token:blacklist:";

    /**
     * 用户权限前缀
     */
    public static final String USER_PERMISSIONS_PREFIX = "user:permissions:";

    /**
     * 角色权限前缀
     */
    public static final String ROLE_PERMISSIONS_PREFIX = "role:permissions:";

    /**
     * 匿名用户
     */
    public static final String ANONYMOUS_USER = "anonymous";

    /**
     * 管理员角色
     */
    public static final String ADMIN_ROLE = "admin";

    /**
     * 普通用户角色
     */
    public static final String USER_ROLE = "user";
}
```

### 3.4 使用示例

```java
// 使用通用常量
if (user.getDeleted() == CommonConstants.DELETED_YES) {
    throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND);
}

// 使用 HTTP 头常量
String requestId = request.getHeader(HttpHeaderConstants.REQUEST_ID);
response.setHeader(HttpHeaderConstants.ACCESS_CONTROL_ALLOW_ORIGIN, "*");

// 使用安全常量
String token = request.getHeader(SecurityConstants.JWT_HEADER);
if (token != null && token.startsWith(SecurityConstants.JWT_PREFIX)) {
    token = token.substring(SecurityConstants.JWT_PREFIX.length());
    // 验证令牌
}
```

## 4. 枚举类

### 4.1 ErrorCodeEnum 错误码枚举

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

### 4.2 DocumentStatusEnum 文档状态枚举

```java
package com.aetherkb.common.enums;

import lombok.Getter;

/**
 * 文档状态枚举
 */
@Getter
public enum DocumentStatusEnum {

    /**
     * 草稿
     */
    DRAFT(1, "草稿"),
    
    /**
     * 审核中
     */
    PENDING(2, "审核中"),
    
    /**
     * 已发布
     */
    PUBLISHED(3, "已发布"),
    
    /**
     * 已下架
     */
    OFFLINE(4, "已下架"),
    
    /**
     * 审核失败
     */
    REJECTED(5, "审核失败"),
    ;

    /**
     * 状态码
     */
    private final Integer code;

    /**
     * 状态名称
     */
    private final String name;

    DocumentStatusEnum(Integer code, String name) {
        this.code = code;
        this.name = name;
    }
}
```

### 4.3 TaskStatusEnum 任务状态枚举

```java
package com.aetherkb.common.enums;

import lombok.Getter;

/**
 * 任务状态枚举
 */
@Getter
public enum TaskStatusEnum {

    /**
     * 待处理
     */
    PENDING(1, "待处理"),
    
    /**
     * 处理中
     */
    PROCESSING(2, "处理中"),
    
    /**
     * 已完成
     */
    COMPLETED(3, "已完成"),
    
    /**
     * 失败
     */
    FAILED(4, "失败"),
    
    /**
     * 取消
     */
    CANCELLED(5, "取消"),
    ;

    /**
     * 状态码
     */
    private final Integer code;

    /**
     * 状态名称
     */
    private final String name;

    TaskStatusEnum(Integer code, String name) {
        this.code = code;
        this.name = name;
    }
}
```

### 4.4 使用示例

```java
// 使用错误码枚举
if (user == null) {
    throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND);
}

// 使用文档状态枚举
document.setStatus(DocumentStatusEnum.DRAFT.getCode());
String statusName = DocumentStatusEnum.valueOf(3).getName();

// 使用任务状态枚举
if (task.getStatus() == TaskStatusEnum.COMPLETED.getCode()) {
    // 处理已完成的任务
}
```

## 5. 配置类

### 5.1 JacksonConfig Jackson 配置

```java
package com.aetherkb.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalDateTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.deser.LocalTimeDeserializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalDateTimeSerializer;
import com.fasterxml.jackson.datatype.jsr310.ser.LocalTimeSerializer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Jackson 配置
 */
@Configuration
public class JacksonConfig {

    /**
     * 日期格式
     */
    private static final String DATE_FORMAT = "yyyy-MM-dd";

    /**
     * 时间格式
     */
    private static final String TIME_FORMAT = "HH:mm:ss";

    /**
     * 日期时间格式
     */
    private static final String DATETIME_FORMAT = "yyyy-MM-dd HH:mm:ss";

    @Bean
    public ObjectMapper objectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();

        // 注册 JavaTimeModule
        JavaTimeModule javaTimeModule = new JavaTimeModule();

        // 序列化配置
        javaTimeModule.addSerializer(LocalDate.class, new LocalDateSerializer(DateTimeFormatter.ofPattern(DATE_FORMAT)));
        javaTimeModule.addSerializer(LocalTime.class, new LocalTimeSerializer(DateTimeFormatter.ofPattern(TIME_FORMAT)));
        javaTimeModule.addSerializer(LocalDateTime.class, new LocalDateTimeSerializer(DateTimeFormatter.ofPattern(DATETIME_FORMAT)));

        // 反序列化配置
        javaTimeModule.addDeserializer(LocalDate.class, new LocalDateDeserializer(DateTimeFormatter.ofPattern(DATE_FORMAT)));
        javaTimeModule.addDeserializer(LocalTime.class, new LocalTimeDeserializer(DateTimeFormatter.ofPattern(TIME_FORMAT)));
        javaTimeModule.addDeserializer(LocalDateTime.class, new LocalDateTimeDeserializer(DateTimeFormatter.ofPattern(DATETIME_FORMAT)));

        objectMapper.registerModule(javaTimeModule);
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        return objectMapper;
    }
}
```

### 5.2 RedisConfig Redis 配置

```java
package com.aetherkb.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 配置
 */
@Configuration
public class RedisConfig {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory redisConnectionFactory) {
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(redisConnectionFactory);

        // 设置键序列化器
        redisTemplate.setKeySerializer(new StringRedisSerializer());
        redisTemplate.setHashKeySerializer(new StringRedisSerializer());

        // 设置值序列化器
        redisTemplate.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        redisTemplate.setHashValueSerializer(new GenericJackson2JsonRedisSerializer());

        redisTemplate.afterPropertiesSet();
        return redisTemplate;
    }
}
```

### 5.3 使用示例

```java
// 使用 RedisTemplate
@Autowired
private RedisTemplate<String, Object> redisTemplate;

// 存储数据
redisTemplate.opsForValue().set("user:1", user, 30, TimeUnit.MINUTES);

// 获取数据
User user = (User) redisTemplate.opsForValue().get("user:1");

// 删除数据
redisTemplate.delete("user:1");
```

## 6. 最佳实践

1. **统一使用**：在项目中统一使用这些基础组件，保持代码一致性
2. **合理扩展**：根据业务需求合理扩展这些基础组件
3. **规范命名**：遵循命名规范，保持代码可读性
4. **充分测试**：为基础组件编写单元测试，确保功能稳定性
5. **文档完善**：为基础组件添加详细的文档和注释

## 7. 总结

Common 模块提供的基础组件为项目提供了统一的基础结构和常量定义，使代码更加规范和一致。通过合理使用这些基础组件，可以提高开发效率，减少代码重复，保证代码质量。

这些基础组件的设计遵循了以下原则：
- **统一性**：提供统一的基础结构和常量定义
- **可扩展性**：设计灵活，便于扩展
- **可读性**：代码风格一致，易于理解
- **可维护性**：结构清晰，易于维护

在项目开发中，应该充分利用这些基础组件，避免重复造轮子，提高开发效率和代码质量。