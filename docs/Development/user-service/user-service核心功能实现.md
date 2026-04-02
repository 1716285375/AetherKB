# user-service 核心功能实现

## 1. 实体类实现

### 1.1 User 实体类
```java
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user")
public class User extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String email;
    private String phone;
    private Integer status;
}
```

### 1.2 Role 实体类
```java
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_role")
public class Role extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String roleName;
    private String roleCode;
    private String description;
}
```

### 1.3 UserRole 实体类
```java
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_user_role")
public class UserRole extends BaseEntity {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long roleId;
}
```

## 2. DTO 实现

### 2.1 LoginRequest
```java
@Data
public class LoginRequest {
    @NotBlank(message = "用户名不能为空")
    private String username;
    
    @NotBlank(message = "密码不能为空")
    private String password;
}
```

### 2.2 RegisterRequest
```java
@Data
public class RegisterRequest {
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度应在3-50之间")
    private String username;
    
    @NotBlank(message = "密码不能为空")
    @Size(min = 6, message = "密码长度至少6位")
    private String password;
    
    private String nickname;
    
    @Email(message = "邮箱格式不正确")
    private String email;
    
    private String phone;
}
```

### 2.3 UserUpdateRequest
```java
@Data
public class UserUpdateRequest {
    private String nickname;
    
    @Email(message = "邮箱格式不正确")
    private String email;
    
    private String phone;
}
```

## 3. VO 实现

### 3.1 UserVO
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

### 3.2 LoginVO
```java
@Data
public class LoginVO {
    private String accessToken;
    private String refreshToken;
    private UserVO user;
}
```

## 4. 服务层实现

### 4.1 UserService
```java
@Service
public class UserServiceImpl implements UserService {
    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private TokenService tokenService;
    
    @Override
    public UserVO register(RegisterRequest request) {
        // 检查用户名是否已存在
        User existingUser = userMapper.selectOne(new QueryWrapper<User>().eq("username", request.getUsername()));
        if (existingUser != null) {
            throw new BusinessException(ErrorCodeEnum.USERNAME_EXISTS);
        }
        
        // 创建新用户
        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(request.getNickname());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setStatus(1);
        
        userMapper.insert(user);
        
        // 转换为 VO
        return convertToUserVO(user);
    }
    
    @Override
    public LoginVO login(LoginRequest request) {
        // 查找用户
        User user = userMapper.selectOne(new QueryWrapper<User>().eq("username", request.getUsername()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCodeEnum.USERNAME_PASSWORD_ERROR);
        }
        
        // 检查用户状态
        if (user.getStatus() != 1) {
            throw new BusinessException(ErrorCodeEnum.USER_DISABLED);
        }
        
        // 生成令牌
        return tokenService.generateTokens(user);
    }
    
    @Override
    public UserVO getCurrentUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND);
        }
        return convertToUserVO(user);
    }
    
    @Override
    public UserVO updateUser(Long userId, UserUpdateRequest request) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND);
        }
        
        // 更新用户信息
        if (request.getNickname() != null) {
            user.setNickname(request.getNickname());
        }
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        
        userMapper.updateById(user);
        return convertToUserVO(user);
    }
    
    @Override
    public void resetPassword(Long userId, String oldPassword, String newPassword) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND);
        }
        
        // 验证旧密码
        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new BusinessException(ErrorCodeEnum.OLD_PASSWORD_ERROR);
        }
        
        // 更新密码
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }
    
    @Override
    public User findByUsername(String username) {
        return userMapper.selectOne(new QueryWrapper<User>().eq("username", username));
    }
    
    private UserVO convertToUserVO(User user) {
        UserVO userVO = new UserVO();
        userVO.setId(user.getId());
        userVO.setUsername(user.getUsername());
        userVO.setNickname(user.getNickname());
        userVO.setEmail(user.getEmail());
        userVO.setPhone(user.getPhone());
        userVO.setStatus(user.getStatus());
        userVO.setCreateTime(user.getCreateTime().toString());
        return userVO;
    }
}
```

### 4.2 TokenService
```java
@Service
public class TokenServiceImpl implements TokenService {
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    @Autowired
    private UserMapper userMapper;
    
    private static final String ACCESS_TOKEN_PREFIX = "access_token:";
    private static final String REFRESH_TOKEN_PREFIX = "refresh_token:";
    private static final String BLACKLIST_PREFIX = "blacklist:";
    private static final long ACCESS_TOKEN_EXPIRE = 3600L; // 1小时
    private static final long REFRESH_TOKEN_EXPIRE = 604800L; // 7天
    
    @Override
    public LoginVO generateTokens(User user) {
        // 生成 access token
        String accessToken = JwtUtils.generateToken(user.getId(), user.getUsername());
        // 生成 refresh token
        String refreshToken = JwtUtils.generateRefreshToken(user.getId(), user.getUsername());
        
        // 存储到 Redis
        redisTemplate.opsForValue().set(ACCESS_TOKEN_PREFIX + accessToken, user.getId(), ACCESS_TOKEN_EXPIRE, TimeUnit.SECONDS);
        redisTemplate.opsForValue().set(REFRESH_TOKEN_PREFIX + refreshToken, user.getId(), REFRESH_TOKEN_EXPIRE, TimeUnit.SECONDS);
        
        // 构建返回对象
        LoginVO loginVO = new LoginVO();
        loginVO.setAccessToken(accessToken);
        loginVO.setRefreshToken(refreshToken);
        
        // 转换用户信息
        UserVO userVO = new UserVO();
        userVO.setId(user.getId());
        userVO.setUsername(user.getUsername());
        userVO.setNickname(user.getNickname());
        userVO.setEmail(user.getEmail());
        userVO.setPhone(user.getPhone());
        userVO.setStatus(user.getStatus());
        userVO.setCreateTime(user.getCreateTime().toString());
        
        loginVO.setUser(userVO);
        return loginVO;
    }
    
    @Override
    public LoginVO refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.getRefreshToken();
        
        // 验证 refresh token
        if (!JwtUtils.validateToken(refreshToken)) {
            throw new BusinessException(ErrorCodeEnum.INVALID_REFRESH_TOKEN);
        }
        
        // 从 Redis 中获取用户 ID
        Long userId = (Long) redisTemplate.opsForValue().get(REFRESH_TOKEN_PREFIX + refreshToken);
        if (userId == null) {
            throw new BusinessException(ErrorCodeEnum.INVALID_REFRESH_TOKEN);
        }
        
        // 获取用户信息
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCodeEnum.USER_NOT_FOUND);
        }
        
        // 删除旧的 refresh token
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + refreshToken);
        
        // 生成新的 tokens
        return generateTokens(user);
    }
    
    @Override
    public void logout(String accessToken) {
        // 将 access token 加入黑名单
        redisTemplate.opsForValue().set(BLACKLIST_PREFIX + accessToken, "", ACCESS_TOKEN_EXPIRE, TimeUnit.SECONDS);
        // 从 Redis 中删除 access token
        redisTemplate.delete(ACCESS_TOKEN_PREFIX + accessToken);
    }
    
    @Override
    public boolean validateToken(String token) {
        // 检查是否在黑名单中
        if (redisTemplate.hasKey(BLACKLIST_PREFIX + token)) {
            return false;
        }
        
        // 检查 Redis 中是否存在
        if (!redisTemplate.hasKey(ACCESS_TOKEN_PREFIX + token)) {
            return false;
        }
        
        // 验证 JWT 令牌
        return JwtUtils.validateToken(token);
    }
    
    @Override
    public Long getUserIdFromToken(String token) {
        return JwtUtils.getUserIdFromToken(token);
    }
}
```

## 5. 控制器实现

### 5.1 UserController
```java
@RestController
@RequestMapping("/api/user")
public class UserController {
    @Autowired
    private UserService userService;
    @Autowired
    private TokenService tokenService;
    @Autowired
    private HttpServletRequest request;
    
    @PostMapping("/register")
    public Result<UserVO> register(@RequestBody @Valid RegisterRequest registerRequest) {
        UserVO userVO = userService.register(registerRequest);
        return Result.success(userVO);
    }
    
    @PostMapping("/login")
    public Result<LoginVO> login(@RequestBody @Valid LoginRequest loginRequest) {
        LoginVO loginVO = userService.login(loginRequest);
        return Result.success(loginVO);
    }
    
    @PostMapping("/refresh")
    public Result<LoginVO> refreshToken(@RequestBody @Valid RefreshTokenRequest refreshTokenRequest) {
        LoginVO loginVO = tokenService.refreshToken(refreshTokenRequest);
        return Result.success(loginVO);
    }
    
    @PostMapping("/logout")
    public Result<Void> logout() {
        String token = request.getHeader("Authorization").replace("Bearer ", "");
        tokenService.logout(token);
        return Result.success();
    }
    
    @GetMapping("/info")
    public Result<UserVO> getCurrentUser() {
        Long userId = (Long) request.getAttribute("userId");
        UserVO userVO = userService.getCurrentUser(userId);
        return Result.success(userVO);
    }
    
    @PutMapping("/update")
    public Result<UserVO> updateUser(@RequestBody @Valid UserUpdateRequest userUpdateRequest) {
        Long userId = (Long) request.getAttribute("userId");
        UserVO userVO = userService.updateUser(userId, userUpdateRequest);
        return Result.success(userVO);
    }
    
    @PostMapping("/reset-password")
    public Result<Void> resetPassword(@RequestBody ResetPasswordRequest resetPasswordRequest) {
        Long userId = (Long) request.getAttribute("userId");
        userService.resetPassword(userId, resetPasswordRequest.getOldPassword(), resetPasswordRequest.getNewPassword());
        return Result.success();
    }
}
```

## 6. 工具类实现

### 6.1 JwtUtils
```java
public class JwtUtils {
    private static final String SECRET_KEY = "your-secret-key"; // 实际使用时应从配置文件读取
    private static final long EXPIRATION_TIME = 3600000; // 1小时
    private static final long REFRESH_EXPIRATION_TIME = 604800000; // 7天
    
    public static String generateToken(Long userId, String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("type", "access");
        
        return Jwts.builder()
                .setClaims(claims)
                .setExpiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                .signWith(SignatureAlgorithm.HS256, SECRET_KEY)
                .compact();
    }
    
    public static String generateRefreshToken(Long userId, String username) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId);
        claims.put("username", username);
        claims.put("type", "refresh");
        
        return Jwts.builder()
                .setClaims(claims)
                .setExpiration(new Date(System.currentTimeMillis() + REFRESH_EXPIRATION_TIME))
                .signWith(SignatureAlgorithm.HS256, SECRET_KEY)
                .compact();
    }
    
    public static boolean validateToken(String token) {
        try {
            Jwts.parser().setSigningKey(SECRET_KEY).parseClaimsJws(token);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
    
    public static Long getUserIdFromToken(String token) {
        Claims claims = Jwts.parser().setSigningKey(SECRET_KEY).parseClaimsJws(token).getBody();
        return (Long) claims.get("userId");
    }
}
```

### 6.2 PasswordUtils
```java
@Component
public class PasswordUtils {
    private final PasswordEncoder passwordEncoder;
    
    public PasswordUtils() {
        this.passwordEncoder = new BCryptPasswordEncoder();
    }
    
    public String encode(String password) {
        return passwordEncoder.encode(password);
    }
    
    public boolean matches(String rawPassword, String encodedPassword) {
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }
}
```

## 7. 配置类实现

### 7.1 SecurityConfig
```java
@Configuration
@EnableWebSecurity
public class SecurityConfig extends WebSecurityConfigurerAdapter {
    @Autowired
    private JwtAuthenticationFilter jwtAuthenticationFilter;
    
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    @Override
    protected void configure(HttpSecurity http) throws Exception {
        http
            .csrf().disable()
            .authorizeRequests()
            .antMatchers("/api/user/register", "/api/user/login", "/api/user/refresh").permitAll()
            .anyRequest().authenticated()
            .and()
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
    }
}
```

### 7.2 JwtAuthenticationFilter
```java
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    @Autowired
    private TokenService tokenService;
    
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        String authorizationHeader = request.getHeader("Authorization");
        
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            String token = authorizationHeader.replace("Bearer ", "");
            
            if (tokenService.validateToken(token)) {
                Long userId = tokenService.getUserIdFromToken(token);
                request.setAttribute("userId", userId);
                
                // 创建认证对象
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                        userId, null, Collections.emptyList());
                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        }
        
        filterChain.doFilter(request, response);
    }
}