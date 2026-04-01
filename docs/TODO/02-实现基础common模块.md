# 实现基础 common 模块

## 模块概述

common 模块是 AetherKB 项目的基础模块，包含所有服务共享的工具类、配置、实体类和通用功能。该模块被其他所有服务模块依赖，提供了项目的基础支撑。

## 目录结构

```
common/
├── src/
│   ├── main/
│   │   ├── java/com/aetherkb/common/
│   │   │   ├── config/          # 通用配置
│   │   │   ├── constant/        # 常量定义
│   │   │   ├── dto/             # 数据传输对象
│   │   │   ├── entity/          # 实体类
│   │   │   ├── exception/       # 异常处理
│   │   │   ├── utils/           # 工具类
│   │   │   └── validator/       # 数据验证
│   │   └── resources/           # 资源文件
│   └── test/                    # 测试代码
└── pom.xml                      # 模块依赖配置
```

## 核心功能

### 1. 通用配置

- **Swagger 配置**：统一的 API 文档配置
- **跨域配置**：处理跨域请求
- **日志配置**：统一的日志格式和级别

### 2. 常量定义

- **业务常量**：业务相关的常量定义
- **错误码**：统一的错误码定义
- **正则表达式**：常用的正则表达式

### 3. 数据传输对象 (DTO)

- **分页查询参数**：统一的分页请求参数
- **响应结果**：统一的 API 响应格式
- **通用查询条件**：通用的查询条件封装

### 4. 实体类

- **基础实体**：包含通用字段的基础实体类
- **用户相关实体**：用户、角色、权限等
- **知识库相关实体**：知识库、文档、向量等

### 5. 异常处理

- **自定义异常**：业务相关的自定义异常
- **全局异常处理器**：统一的异常处理逻辑

### 6. 工具类

- **日期工具**：日期时间处理
- **加密工具**：密码加密、token 生成等
- **字符串工具**：字符串处理
- **文件工具**：文件操作
- **校验工具**：数据校验

### 7. 数据验证

- **自定义验证注解**：业务相关的验证规则
- **验证器配置**：验证器的全局配置

## 实现步骤

### 步骤 1：创建基础目录结构

1. 在 `common/src/main/java/com/aetherkb/common/` 下创建以下目录：
   - `config/`
   - `constant/`
   - `dto/`
   - `entity/`
   - `exception/`
   - `utils/`
   - `validator/`

2. 在 `common/src/main/resources/` 下创建必要的资源文件。

### 步骤 2：实现核心功能

#### 2.1 通用配置

**Swagger 配置**：

```java
package com.aetherkb.common.config;

import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SwaggerConfig {
    @Bean
    public GroupedOpenApi publicApi() {
        return GroupedOpenApi.builder()
                .group("public")
                .pathsToMatch("/**")
                .build();
    }
}
```

**跨域配置**：

```java
package com.aetherkb.common.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class CorsConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                .allowedOrigins("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }
}
```

#### 2.2 常量定义

**错误码常量**：

```java
package com.aetherkb.common.constant;

public class ErrorCode {
    // 系统错误
    public static final int SYSTEM_ERROR = 50000;
    public static final int PARAM_ERROR = 40000;
    public static final int UNAUTHORIZED = 40100;
    public static final int FORBIDDEN = 40300;
    public static final int NOT_FOUND = 40400;
    
    // 业务错误
    public static final int USER_EXIST = 10001;
    public static final int USER_NOT_FOUND = 10002;
    public static final int PASSWORD_ERROR = 10003;
    public static final int KNOWLEDGE_BASE_NOT_FOUND = 20001;
    public static final int DOCUMENT_UPLOAD_ERROR = 20002;
}
```

#### 2.3 数据传输对象

**响应结果**：

```java
package com.aetherkb.common.dto;

import lombok.Data;

@Data
public class R<T> {
    private int code;
    private String message;
    private T data;
    
    private R(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }
    
    public static <T> R<T> success(T data) {
        return new R<>(200, "success", data);
    }
    
    public static <T> R<T> success() {
        return new R<>(200, "success", null);
    }
    
    public static <T> R<T> error(int code, String message) {
        return new R<>(code, message, null);
    }
}
```

**分页查询参数**：

```java
package com.aetherkb.common.dto;

import lombok.Data;

@Data
public class PageRequest {
    private int page = 1;
    private int size = 10;
    private String keyword;
}
```

#### 2.4 实体类

**基础实体**：

```java
package com.aetherkb.common.entity;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class BaseEntity {
    private Long id;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private Integer deleted;
}
```

#### 2.5 异常处理

**自定义异常**：

```java
package com.aetherkb.common.exception;

import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {
    private int code;
    
    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
    
    public BusinessException(int code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }
}
```

**全局异常处理器**：

```java
package com.aetherkb.common.exception;

import com.aetherkb.common.dto.R;
import com.aetherkb.common.constant.ErrorCode;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    
    @ExceptionHandler(BusinessException.class)
    public R<?> handleBusinessException(BusinessException e) {
        return R.error(e.getCode(), e.getMessage());
    }
    
    @ExceptionHandler(Exception.class)
    public R<?> handleException(Exception e) {
        return R.error(ErrorCode.SYSTEM_ERROR, "系统内部错误: " + e.getMessage());
    }
}
```

#### 2.6 工具类

**日期工具**：

```java
package com.aetherkb.common.utils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DateUtils {
    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    public static String format(LocalDateTime date) {
        return date.format(FORMATTER);
    }
    
    public static LocalDateTime parse(String dateStr) {
        return LocalDateTime.parse(dateStr, FORMATTER);
    }
}
```

**加密工具**：

```java
package com.aetherkb.common.utils;

import org.springframework.util.DigestUtils;

public class EncryptUtils {
    public static String md5(String str) {
        return DigestUtils.md5DigestAsHex(str.getBytes());
    }
    
    public static String encryptPassword(String password, String salt) {
        return md5(password + salt);
    }
}
```

### 步骤 3：配置模块依赖

在 `common/pom.xml` 中添加必要的依赖：

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 
         http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>com.aetherkb</groupId>
        <artifactId>ai-knowledge-platform</artifactId>
        <version>1.0.0-SNAPSHOT</version>
    </parent>

    <artifactId>common</artifactId>
    <name>Common</name>
    <description>通用模块</description>

    <dependencies>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
        </dependency>
        <dependency>
            <groupId>org.mapstruct</groupId>
            <artifactId>mapstruct</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springdoc</groupId>
            <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

### 步骤 4：测试验证

1. **单元测试**：为工具类和核心功能编写单元测试
2. **集成测试**：验证模块在其他服务中的使用情况
3. **代码质量检查**：确保代码符合项目规范

## 最佳实践

1. **代码复用**：将所有可复用的代码放在 common 模块中
2. **命名规范**：遵循项目的命名规范，保持代码风格一致
3. **文档完善**：为核心功能和复杂逻辑添加文档注释
4. **版本控制**：定期更新依赖版本，确保安全性和兼容性
5. **性能优化**：关注工具类的性能，避免不必要的计算和资源消耗

## 后续扩展

随着项目的发展，common 模块可以扩展以下功能：

1. **缓存管理**：添加 Redis 缓存工具类
2. **消息队列**：添加消息队列相关的工具类
3. **分布式锁**：添加分布式锁实现
4. **安全框架**：添加安全相关的工具类和配置
5. **国际化**：添加国际化支持

通过不断完善 common 模块，可以提高项目的开发效率和代码质量，为整个项目提供坚实的基础支撑。