package com.aetherkb.userservice;

import com.aetherkb.userservice.dto.LoginRequest;
import com.aetherkb.userservice.dto.RegisterRequest;
import com.aetherkb.userservice.entity.User;
import com.aetherkb.userservice.mapper.UserMapper;
import com.aetherkb.userservice.service.UserService;
import com.aetherkb.userservice.utils.PasswordUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UserService 集成测试
 * 使用 TestContainers 进行真实数据库测试
 */
@SpringBootTest
@Testcontainers
@Sql(scripts = "/schema.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class UserServiceIntegrationTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.4")
            .withDatabaseName("aetherkb_test")
            .withUsername("root")
            .withPassword("root123");

    @DynamicPropertySource
    static void configureTestProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", mysql::getJdbcUrl);
        registry.add("spring.datasource.username", mysql::getUsername);
        registry.add("spring.datasource.password", mysql::getPassword);
    }

    @Autowired
    private UserService userService;

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordUtils passwordUtils;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        // 清理数据
        jdbcTemplate.execute("DELETE FROM sys_user");
    }

    @Test
    @Transactional
    void testRegister_Success() {
        // 准备测试数据
        RegisterRequest request = new RegisterRequest();
        request.setUsername("testuser");
        request.setPassword("password123");
        request.setEmail("test@example.com");

        // 执行测试
        var result = userService.register(request);

        // 验证结果
        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("test@example.com", result.getEmail());

        // 验证数据库中是否有记录
        User savedUser = userMapper.selectByUsername("testuser");
        assertNotNull(savedUser);
        assertTrue(passwordUtils.matches("password123", savedUser.getPassword()));
    }

    @Test
    @Transactional
    void testLogin_Success() {
        // 准备测试数据 - 先注册用户
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("testuser");
        registerRequest.setPassword("password123");
        registerRequest.setEmail("test@example.com");
        userService.register(registerRequest);

        // 准备登录请求
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("password123");

        // 执行测试
        var result = userService.login(loginRequest);

        // 验证结果
        assertNotNull(result);
        assertNotNull(result.getAccessToken());
        assertNotNull(result.getRefreshToken());
        assertNotNull(result.getUser());
        assertEquals("testuser", result.getUser().getUsername());
    }

    @Test
    @Transactional
    void testLogin_WrongPassword() {
        // 准备测试数据 - 先注册用户
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("testuser");
        registerRequest.setPassword("password123");
        registerRequest.setEmail("test@example.com");
        userService.register(registerRequest);

        // 准备登录请求（错误密码）
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("wrongpassword");

        // 执行测试并验证异常
        assertThrows(RuntimeException.class, () -> {
            userService.login(loginRequest);
        });
    }

    @Test
    @Transactional
    void testGetCurrentUser_Success() {
        // 准备测试数据 - 先注册用户
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("testuser");
        registerRequest.setPassword("password123");
        registerRequest.setEmail("test@example.com");
        var registeredUser = userService.register(registerRequest);

        // 获取用户 ID
        Long userId = registeredUser.getId();

        // 执行测试
        var result = userService.getCurrentUser(userId);

        // 验证结果
        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("test@example.com", result.getEmail());
    }

    @Test
    @Transactional
    void testUpdateUser_Success() {
        // 准备测试数据 - 先注册用户
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("testuser");
        registerRequest.setPassword("password123");
        registerRequest.setEmail("test@example.com");
        var registeredUser = userService.register(registerRequest);

        Long userId = registeredUser.getId();

        // 准备更新请求
        var updateRequest = new com.aetherkb.userservice.dto.UserUpdateRequest();
        updateRequest.setNickname("updateduser");
        updateRequest.setEmail("updated@example.com");

        // 执行测试
        var result = userService.updateUser(userId, updateRequest);

        // 验证结果
        assertNotNull(result);
        assertEquals("testuser", result.getUsername());
        assertEquals("updateduser", result.getNickname());
        assertEquals("updated@example.com", result.getEmail());

        // 验证数据库中的记录
        User updatedUser = userMapper.selectById(userId);
        assertEquals("testuser", updatedUser.getUsername());
        assertEquals("updateduser", updatedUser.getNickname());
        assertEquals("updated@example.com", updatedUser.getEmail());
    }

    @Test
    @Transactional
    void testResetPassword_Success() {
        // 准备测试数据 - 先注册用户
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("testuser");
        registerRequest.setPassword("oldpassword123");
        registerRequest.setEmail("test@example.com");
        userService.register(registerRequest);

        Long userId = userMapper.selectByUsername("testuser").getId();

        // 执行测试 - 重置密码
        userService.resetPassword(userId, "oldpassword123", "newpassword123");

        // 验证新密码是否有效
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("newpassword123");
        var loginResult = userService.login(loginRequest);

        assertNotNull(loginResult);
        assertNotNull(loginResult.getAccessToken());
    }

    @Test
    @Transactional
    void testDeleteUser_Success() {
        // 准备测试数据 - 先注册用户
        RegisterRequest registerRequest = new RegisterRequest();
        registerRequest.setUsername("testuser");
        registerRequest.setPassword("password123");
        registerRequest.setEmail("test@example.com");
        var registeredUser = userService.register(registerRequest);

        Long userId = registeredUser.getId();

        // 删除用户
        userMapper.deleteById(userId);

        // 验证用户已被删除
        User deletedUser = userMapper.selectById(userId);
        assertNull(deletedUser);

        User byUsername = userMapper.selectByUsername("testuser");
        assertNull(byUsername);
    }
}
