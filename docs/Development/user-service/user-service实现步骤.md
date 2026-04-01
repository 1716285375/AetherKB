# user-service 实现步骤

## 实现策略

采用**最小可用闭环**策略，先实现核心认证功能，再逐步扩展其他功能。

## 实现步骤

### 第 1 步：创建项目结构

```text
user-service
├── src/main/java/com/aetherkb/user/
│   ├── controller/     # 控制器层
│   ├── service/        # 服务层
│   ├── mapper/         # 数据访问层
│   ├── dto/            # 数据传输对象
│   ├── entity/         # 实体类
│   ├── vo/             # 视图对象
│   ├── config/         # 配置类
│   ├── utils/          # 工具类
│   └── exception/      # 异常处理
├── src/main/resources/
│   ├── application.yml # 配置文件
│   └── mapper/         # MyBatis 映射文件
└── pom.xml             # 依赖配置
```

### 第 2 步：配置依赖

在 `user-service/pom.xml` 中添加依赖：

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

    <artifactId>user-service</artifactId>
    <name>User Service</name>
    <description>用户服务</description>

    <dependencies>
        <!-- 公共模块 -->
        <dependency>
            <groupId>com.aetherkb</groupId>
            <artifactId>common</artifactId>
            <version>${project.version}</version>
        </dependency>

        <!-- Spring Boot -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-security</artifactId>
        </dependency>

        <!-- MyBatis-Plus -->
        <dependency>
            <groupId>com.baomidou</groupId>
            <artifactId>mybatis-plus-boot-starter</artifactId>
        </dependency>

        <!-- Redis -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-data-redis</artifactId>
        </dependency>

        <!-- JWT -->
        <dependency>
            <groupId>io.jsonwebtoken</groupId>
            <artifactId>jjwt</artifactId>
            <version>0.12.6</version>
        </dependency>

        <!-- 数据库 -->
        <dependency>
            <groupId>com.mysql</groupId>
            <artifactId>mysql-connector-j</artifactId>
        </dependency>

        <!-- 工具 -->
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
        </dependency>
        <dependency>
            <groupId>org.mapstruct</groupId>
            <artifactId>mapstruct</artifactId>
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

### 第 3 步：实现实体类

#### 3.1 User 实体

```java
package com.aetherkb.user.entity;

import com.aetherkb.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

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

#### 3.2 Role 实体

```java
package com.aetherkb.user.entity;

import com.aetherkb.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class Role extends BaseEntity {
    private String roleName;
    private String roleCode;
    private String description;
}
```

#### 3.3 UserRole 实体

```java
package com.aetherkb.user.entity;

import com.aetherkb.common.entity.BaseEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserRole extends BaseEntity {
    private Long userId;
    private Long roleId;
}
```

### 第 4 步：实现 DTO 类

#### 4.1 LoginRequest

```java
package com.aetherkb.user.dto;

import lombok.Data;

@Data
public class LoginRequest {
    private String username;
    private String password;
}
```

#### 4.2 RegisterRequest

```java
package com.aetherkb.user.dto;

import lombok.Data;

@Data
public class RegisterRequest {
    private String username;
    private String password;
    private String nickname;
    private String email;
    private String phone;
}
```

#### 4.3 RefreshTokenRequest

```java
package com.aetherkb.user.dto;

import lombok.Data;

@Data
public class RefreshTokenRequest {
    private String refreshToken;
}
```

#### 4.4 UserUpdateRequest

```java
package com.aetherkb.user.dto;

import lombok.Data;

@Data
public class UserUpdateRequest {
    private String nickname;
    private String email;
    private String phone;
}
```

### 第 5 步：实现 VO 类

#### 5.1 UserVO

```java
package com.aetherkb.user.vo;

import lombok.Data;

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

#### 5.2 LoginVO

```java
package com.aetherkb.user.vo;

import lombok.Data;

@Data
public class LoginVO {
    private String accessToken;
    private String refreshToken;
    private UserVO user;
}
```

### 第 6 步：实现 Mapper 接口

#### 6.1 UserMapper

```java
package com.aetherkb.user.mapper;

import com.aetherkb.user.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface UserMapper extends BaseMapper<User> {
    User selectByUsername(String username);
}
```

#### 6.2 RoleMapper

```java
package com.aetherkb.user.mapper;

import com.aetherkb.user.entity.Role;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface RoleMapper extends BaseMapper<Role> {
}
```

#### 6.3 UserRoleMapper

```java
package com.aetherkb.user.mapper;

import com.aetherkb.user.entity.UserRole;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

public interface UserRoleMapper extends BaseMapper<UserRole> {
}
```

### 第 7 步：实现工具类

#### 7.1 JwtUtils

```java
package com.aetherkb.user.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.Map;

@Component
public class JwtUtils {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.access-token-expiration}")
    private long accessTokenExpiration;

    @Value("${jwt.refresh-token-expiration}")
    private long refreshTokenExpiration;

    public String generateAccessToken(Map<String, Object> claims) {
        return generateToken(claims, accessTokenExpiration);
    }

    public String generateRefreshToken(Map<String, Object> claims) {
        return generateToken(claims, refreshTokenExpiration);
    }

    private String generateToken(Map<String, Object> claims, long expiration) {
        return Jwts.builder()
                .setClaims(claims)
                .setExpiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(SignatureAlgorithm.HS256, secret)
                .compact();
    }

    public Claims parseToken(String token) {
        return Jwts.parser()
                .setSigningKey(secret)
                .parseClaimsJws(token)
                .getBody();
    }

    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
```

#### 7.2 PasswordUtils

```java
package com.aetherkb.user.utils;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class PasswordUtils {

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public String encrypt(String password) {
        return passwordEncoder.encode(password);
    }

    public boolean matches(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }
}
```

### 第 8 步：实现服务层

#### 8.1 UserService

```java
package com.aetherkb.user.service;

import com.aetherkb.user.dto.LoginRequest;
import com.aetherkb.user.dto.RegisterRequest;
import com.aetherkb.user.dto.UserUpdateRequest;
import com.aetherkb.user.entity.User;
import com.aetherkb.user.vo.LoginVO;
import com.aetherkb.user.vo.UserVO;

public interface UserService {
    UserVO register(RegisterRequest request);
    LoginVO login(LoginRequest request);
    UserVO getCurrentUser(Long userId);
    UserVO updateUser(Long userId, UserUpdateRequest request);
    void resetPassword(Long userId, String oldPassword, String newPassword);
    User findByUsername(String username);
}
```

#### 8.2 TokenService

```java
package com.aetherkb.user.service;

import com.aetherkb.user.dto.RefreshTokenRequest;
import com.aetherkb.user.vo.LoginVO;

public interface TokenService {
    LoginVO refreshToken(RefreshTokenRequest request);
    void logout(String accessToken);
    boolean validateToken(String token);
    Long getUserIdFromToken(String token);
}
```

#### 8.3 UserServiceImpl

```java
package com.aetherkb.user.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import com.aetherkb.user.dto.LoginRequest;
import com.aetherkb.user.dto.RegisterRequest;
import com.aetherkb.user.dto.UserUpdateRequest;
import com.aetherkb.user.entity.User;
import com.aetherkb.user.mapper.UserMapper;
import com.aetherkb.user.service.UserService;
import com.aetherkb.user.utils.JwtUtils;
import com.aetherkb.user.utils.PasswordUtils;
import com.aetherkb.user.vo.LoginVO;
import com.aetherkb.user.vo.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordUtils passwordUtils;

    @Autowired
    private JwtUtils jwtUtils;

    @Override
    @Transactional
    public UserVO register(RegisterRequest request) {
        // 检查用户名是否已存在
        if (userMapper.selectByUsername(request.getUsername()) != null) {
            throw new BusinessException(ErrorCodeEnum.USER_EXIST.getCode(), "用户名已存在");
        }

        // 创建用户
        User user = new User();
        BeanUtils.copyProperties(request, user);
        user.setPassword(passwordUtils.encrypt(request.getPassword()));
        user.setStatus(1); // 启用状态
        userMapper.insert(user);

        // 转换为 VO
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public LoginVO login(LoginRequest request) {
        // 查找用户
        User user = userMapper.selectByUsername(request.getUsername());
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 验证密码
        if (!passwordUtils.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCodeEnum.PASSWORD_ERROR.getCode(), "密码错误");
        }

        // 验证用户状态
        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCodeEnum.FORBIDDEN.getCode(), "用户已禁用");
        }

        // 生成令牌
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("username", user.getUsername());

        String accessToken = jwtUtils.generateAccessToken(claims);
        String refreshToken = jwtUtils.generateRefreshToken(claims);

        // 构建响应
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);

        LoginVO loginVO = new LoginVO();
        loginVO.setAccessToken(accessToken);
        loginVO.setRefreshToken(refreshToken);
        loginVO.setUser(userVO);

        return loginVO;
    }

    @Override
    public UserVO getCurrentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    @Transactional
    public UserVO updateUser(Long userId, UserUpdateRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 更新用户信息
        BeanUtils.copyProperties(request, user);
        userMapper.updateById(user);

        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    @Transactional
    public void resetPassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 验证旧密码
        if (!passwordUtils.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(ErrorCodeEnum.PASSWORD_ERROR.getCode(), "旧密码错误");
        }

        // 更新密码
        user.setPassword(passwordUtils.encrypt(newPassword));
        userMapper.updateById(user);
    }

    @Override
    public User findByUsername(String username) {
        return userMapper.selectByUsername(username);
    }
}
```

#### 8.4 TokenServiceImpl

```java
package com.aetherkb.user.service.impl;

import com.aetherkb.common.exception.BusinessException;
import com.aetherkb.common.enums.ErrorCodeEnum;
import com.aetherkb.user.dto.RefreshTokenRequest;
import com.aetherkb.user.entity.User;
import com.aetherkb.user.mapper.UserMapper;
import com.aetherkb.user.service.TokenService;
import com.aetherkb.user.utils.JwtUtils;
import com.aetherkb.user.vo.LoginVO;
import com.aetherkb.user.vo.UserVO;
import io.jsonwebtoken.Claims;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
public class TokenServiceImpl implements TokenService {

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String TOKEN_PREFIX = "token:";
    private static final String BLACKLIST_PREFIX = "blacklist:";

    @Override
    public LoginVO refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();

        // 验证 refresh token
        if (!jwtUtils.validateToken(refreshToken)) {
            throw new BusinessException(ErrorCodeEnum.UNAUTHORIZED.getCode(), "刷新令牌无效");
        }

        // 解析令牌
        Claims claims = jwtUtils.parseToken(refreshToken);
        Long userId = Long.parseLong(claims.get("userId").toString());

        // 查找用户
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND.getCode(), "用户不存在");
        }

        // 生成新的令牌
        Map<String, Object> newClaims = new HashMap<>();
        newClaims.put("userId", user.getId());
        newClaims.put("username", user.getUsername());

        String accessToken = jwtUtils.generateAccessToken(newClaims);
        String newRefreshToken = jwtUtils.generateRefreshToken(newClaims);

        // 存储到 Redis
        storeToken(accessToken, userId);
        storeToken(newRefreshToken, userId);

        // 构建响应
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);

        LoginVO loginVO = new LoginVO();
        loginVO.setAccessToken(accessToken);
        loginVO.setRefreshToken(newRefreshToken);
        loginVO.setUser(userVO);

        return loginVO;
    }

    @Override
    public void logout(String accessToken) {
        // 添加到黑名单
        Claims claims = jwtUtils.parseToken(accessToken);
        long expiration = claims.getExpiration().getTime() - System.currentTimeMillis();
        redisTemplate.opsForValue().set(BLACKLIST_PREFIX + accessToken, "1", expiration, TimeUnit.MILLISECONDS);

        // 从 Redis 中删除
        redisTemplate.delete(TOKEN_PREFIX + accessToken);
    }

    @Override
    public boolean validateToken(String token) {
        // 检查是否在黑名单中
        if (redisTemplate.hasKey(BLACKLIST_PREFIX + token)) {
            return false;
        }

        // 检查令牌是否有效
        return jwtUtils.validateToken(token);
    }

    @Override
    public Long getUserIdFromToken(String token) {
        Claims claims = jwtUtils.parseToken(token);
        return Long.parseLong(claims.get("userId").toString());
    }

    private void storeToken(String token, Long userId) {
        Claims claims = jwtUtils.parseToken(token);
        long expiration = claims.getExpiration().getTime() - System.currentTimeMillis();
        redisTemplate.opsForValue().set(TOKEN_PREFIX + token, userId, expiration, TimeUnit.MILLISECONDS);
    }
}
```

### 第 9 步：实现控制器

#### 9.1 UserController

```java
package com.aetherkb.user.controller;

import com.aetherkb.common.dto.Result;
import com.aetherkb.user.dto.LoginRequest;
import com.aetherkb.user.dto.RegisterRequest;
import com.aetherkb.user.dto.RefreshTokenRequest;
import com.aetherkb.user.dto.UserUpdateRequest;
import com.aetherkb.user.service.TokenService;
import com.aetherkb.user.service.UserService;
import com.aetherkb.user.vo.LoginVO;
import com.aetherkb.user.vo.UserVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/user")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private TokenService tokenService;

    @PostMapping("/register")
    public Result<UserVO> register(@RequestBody RegisterRequest request) {
        UserVO userVO = userService.register(request);
        return Result.success(userVO);
    }

    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody LoginRequest request) {
        LoginVO loginVO = userService.login(request);
        return Result.success(loginVO);
    }

    @PostMapping("/refresh")
    public Result<LoginVO> refresh(@RequestBody RefreshTokenRequest request) {
        LoginVO loginVO = tokenService.refreshToken(request);
        return Result.success(loginVO);
    }

    @PostMapping("/logout")
    public Result<Void> logout(Authentication authentication) {
        // 从认证信息中获取令牌
        // 实际实现中，需要从请求头中获取令牌
        String token = authentication.getCredentials().toString();
        tokenService.logout(token);
        return Result.success();
    }

    @GetMapping("/info")
    public Result<UserVO> getCurrentUser(Authentication authentication) {
        // 从认证信息中获取用户ID
        Long userId = (Long) authentication.getPrincipal();
        UserVO userVO = userService.getCurrentUser(userId);
        return Result.success(userVO);
    }

    @PutMapping("/update")
    public Result<UserVO> updateUser(@RequestBody UserUpdateRequest request, Authentication authentication) {
        Long userId = (Long) authentication.getPrincipal();
        UserVO userVO = userService.updateUser(userId, request);
        return Result.success(userVO);
    }
}
```

### 第 10 步：配置安全和 Redis

#### 10.1 SecurityConfig

```java
package com.aetherkb.user.config;

import com.aetherkb.user.service.TokenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private TokenService tokenService;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .authorizeRequests(authorize -> authorize
                .requestMatchers("/api/user/register", "/api/user/login", "/api/user/refresh").permitAll()
                .anyRequest().authenticated()
            )
            .addFilterBefore(new JwtAuthenticationFilter(tokenService), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
```

#### 10.2 JwtAuthenticationFilter

```java
package com.aetherkb.user.config;

import com.aetherkb.user.service.TokenService;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final TokenService tokenService;

    public JwtAuthenticationFilter(TokenService tokenService) {
        this.tokenService = tokenService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String token = extractToken(request);

        if (token != null && tokenService.validateToken(token)) {
            Long userId = tokenService.getUserIdFromToken(token);
            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userId, token);
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }

    private String extractToken(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
```

#### 10.3 配置文件

在 `application.yml` 中添加配置：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/aetherkb?useUnicode=true&characterEncoding=utf8&useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: 123456
    driver-class-name: com.mysql.cj.jdbc.Driver

  redis:
    host: localhost
    port: 6379
    password:
    database: 0

mybatis-plus:
  mapper-locations: classpath:mapper/**/*.xml
  type-aliases-package: com.aetherkb.user.entity
  global-config:
    db-config:
      id-type: auto
      logic-delete-field: deleted
      logic-delete-value: 1
      logic-not-delete-value: 0

jwt:
  secret: your-secret-key
  access-token-expiration: 3600000 # 1小时
  refresh-token-expiration: 86400000 # 24小时

server:
  port: 8081
  servlet:
    context-path: /user
```

### 第 11 步：测试验证

1. **注册接口**：`POST /api/user/register`
2. **登录接口**：`POST /api/user/login`
3. **刷新令牌接口**：`POST /api/user/refresh`
4. **获取用户信息接口**：`GET /api/user/info`
5. **更新用户信息接口**：`PUT /api/user/update`

### 第 12 步：与网关集成

1. **配置网关路由**：

```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: user-service
          uri: http://localhost:8081
          predicates:
            - Path=/user/**
          filters:
            - StripPrefix=1
```

2. **配置网关认证过滤器**：

```java
@Component
public class AuthFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        
        // 白名单放行
        if (path.startsWith("/user/api/user/register") || path.startsWith("/user/api/user/login") || path.startsWith("/user/api/user/refresh")) {
            return chain.filter(exchange);
        }

        // 获取令牌
        String token = exchange.getRequest().getHeaders().getFirst("Authorization");
        if (token == null || !token.startsWith("Bearer ")) {
            return unauthorized(exchange);
        }

        token = token.substring(7);

        // 验证令牌
        // 这里可以调用 user-service 的验证接口，或者使用共享的 JWT 工具

        // 解析用户信息
        // 透传用户ID
        exchange.getRequest().mutate().header("X-User-Id", "userId").build();

        return chain.filter(exchange);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange) {
        exchange.getResponse().setStatusCode(HttpStatus.UNAUTHORIZED);
        return exchange.getResponse().setComplete();
    }

    @Override
    public int getOrder() {
        return -100;
    }
}
```

## 实现要点

1. **密码安全**：使用 BCrypt 加密存储密码，不存储明文密码
2. **令牌管理**：使用 JWT 生成令牌，Redis 存储令牌和黑名单
3. **异常处理**：统一使用 `BusinessException` 处理业务异常
4. **分层设计**：严格遵循 Controller/Service/Mapper 分层
5. **DTO/VO 分离**：使用 DTO 接收请求，使用 VO 返回响应
6. **安全配置**：使用 Spring Security 进行权限控制
7. **集成测试**：测试核心功能是否正常工作

## 常见问题及解决方案

1. **令牌验证失败**：
   - 检查 JWT 密钥是否一致
   - 检查令牌是否过期
   - 检查令牌是否在黑名单中

2. **密码验证失败**：
   - 检查密码加密方式是否正确
   - 检查密码输入是否正确

3. **数据库连接失败**：
   - 检查数据库配置是否正确
   - 检查数据库服务是否运行

4. **Redis 连接失败**：
   - 检查 Redis 配置是否正确
   - 检查 Redis 服务是否运行

5. **接口访问权限问题**：
   - 检查 Spring Security 配置是否正确
   - 检查令牌是否有效

通过以上步骤，可以成功实现 user-service 模块的核心功能，为整个 AetherKB 项目提供安全、可靠的用户认证和授权服务。