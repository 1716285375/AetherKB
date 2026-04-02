# user-service 接口测试与 Postman 测试

## 1. 接口测试示例

### 1.1 使用 RestAssured 进行接口测试

```java
package com.aetherkb.userservice.test;

import com.aetherkb.userservice.dto.LoginRequest;
import com.aetherkb.userservice.dto.RegisterRequest;
import com.aetherkb.userservice.dto.UserUpdateRequest;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class UserServiceApiTest {

    @BeforeAll
    static void setUp() {
        // 设置基础 URL
        RestAssured.baseURI = "http://localhost:8081";
        RestAssured.basePath = "/user";
    }

    @Test
    void testRegister() {
        // 准备测试数据
        RegisterRequest request = new RegisterRequest();
        request.setUsername("testuser" + System.currentTimeMillis());
        request.setPassword("password123");
        request.setEmail("test" + System.currentTimeMillis() + "@example.com");

        // 执行测试
        given()
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post("/register")
                .then()
                .statusCode(200)
                .body("code", equalTo(200))
                .body("data.username", equalTo(request.getUsername()))
                .body("data.token", notNullValue())
                .body("data.refreshToken", notNullValue());
    }

    @Test
    void testLogin() {
        // 准备测试数据
        LoginRequest request = new LoginRequest();
        request.setUsername("testuser");
        request.setPassword("password123");

        // 执行测试
        given()
                .contentType(ContentType.JSON)
                .body(request)
                .when()
                .post("/login")
                .then()
                .statusCode(200)
                .body("code", equalTo(200))
                .body("data.username", equalTo(request.getUsername()))
                .body("data.token", notNullValue())
                .body("data.refreshToken", notNullValue());
    }

    @Test
    void testGetUserInfo() {
        // 先登录获取令牌
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("password123");

        String token = given()
                .contentType(ContentType.JSON)
                .body(loginRequest)
                .when()
                .post("/login")
                .then()
                .extract()
                .path("data.token");

        // 执行测试
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/info")
                .then()
                .statusCode(200)
                .body("code", equalTo(200))
                .body("data.username", equalTo("testuser"));
    }

    @Test
    void testUpdateUser() {
        // 先登录获取令牌
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("password123");

        String token = given()
                .contentType(ContentType.JSON)
                .body(loginRequest)
                .when()
                .post("/login")
                .then()
                .extract()
                .path("data.token");

        // 准备测试数据
        UserUpdateRequest updateRequest = new UserUpdateRequest();
        updateRequest.setEmail("updated@example.com");

        // 执行测试
        given()
                .header("Authorization", "Bearer " + token)
                .contentType(ContentType.JSON)
                .body(updateRequest)
                .when()
                .put("/update")
                .then()
                .statusCode(200)
                .body("code", equalTo(200))
                .body("data.email", equalTo("updated@example.com"));
    }

    @Test
    void testResetPassword() {
        // 先登录获取令牌
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("password123");

        String token = given()
                .contentType(ContentType.JSON)
                .body(loginRequest)
                .when()
                .post("/login")
                .then()
                .extract()
                .path("data.token");

        // 执行测试
        given()
                .header("Authorization", "Bearer " + token)
                .param("newPassword", "newpassword123")
                .when()
                .post("/reset-password")
                .then()
                .statusCode(200)
                .body("code", equalTo(200))
                .body("message", equalTo("密码重置成功"));
    }

    @Test
    void testLogout() {
        // 先登录获取令牌
        LoginRequest loginRequest = new LoginRequest();
        loginRequest.setUsername("testuser");
        loginRequest.setPassword("password123");

        String token = given()
                .contentType(ContentType.JSON)
                .body(loginRequest)
                .when()
                .post("/login")
                .then()
                .extract()
                .path("data.token");

        // 执行测试
        given()
                .header("Authorization", "Bearer " + token)
                .when()
                .post("/logout")
                .then()
                .statusCode(200)
                .body("code", equalTo(200))
                .body("message", equalTo("登出成功"));
    }
}
```

## 2. 使用 Postman 进行接口测试

### 2.1 注册接口测试

- **请求方法**：POST
- **请求 URL**：http://localhost:8081/user/register
- **请求体**：
  ```json
  {
    "username": "testuser",
    "password": "password123",
    "email": "test@example.com"
  }
  ```
- **预期响应**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "id": 1,
      "username": "testuser",
      "email": "test@example.com",
      "token": "eyJhbGciOiJIUzI1NiJ9...",
      "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
    }
  }
  ```

### 2.2 登录接口测试

- **请求方法**：POST
- **请求 URL**：http://localhost:8081/user/login
- **请求体**：
  ```json
  {
    "username": "testuser",
    "password": "password123"
  }
  ```
- **预期响应**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "id": 1,
      "username": "testuser",
      "email": "test@example.com",
      "token": "eyJhbGciOiJIUzI1NiJ9...",
      "refreshToken": "eyJhbGciOiJIUzI1NiJ9..."
    }
  }
  ```

### 2.3 获取用户信息接口测试

- **请求方法**：GET
- **请求 URL**：http://localhost:8081/user/info
- **请求头**：
  - Authorization: Bearer {token}
- **预期响应**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "id": 1,
      "username": "testuser",
      "email": "test@example.com",
      "createdAt": "2026-04-01T12:00:00",
      "updatedAt": "2026-04-01T12:00:00"
    }
  }
  ```

### 2.4 更新用户信息接口测试

- **请求方法**：PUT
- **请求 URL**：http://localhost:8081/user/update
- **请求头**：
  - Authorization: Bearer {token}
- **请求体**：
  ```json
  {
    "username": "updateduser",
    "email": "updated@example.com"
  }
  ```
- **预期响应**：
  ```json
  {
    "code": 200,
    "message": "success",
    "data": {
      "id": 1,
      "username": "updateduser",
      "email": "updated@example.com",
      "createdAt": "2026-04-01T12:00:00",
      "updatedAt": "2026-04-01T12:30:00"
    }
  }
  ```

### 2.5 重置密码接口测试

- **请求方法**：POST
- **请求 URL**：http://localhost:8081/user/reset-password
- **请求头**：
  - Authorization: Bearer {token}
- **请求参数**：
  - newPassword: newpassword123
- **预期响应**：
  ```json
  {
    "code": 200,
    "message": "密码重置成功",
    "data": null
  }
  ```

### 2.6 登出接口测试

- **请求方法**：POST
- **请求 URL**：http://localhost:8081/user/logout
- **请求头**：
  - Authorization: Bearer {token}
- **预期响应**：
  ```json
  {
    "code": 200,
    "message": "登出成功",
    "data": null
  }
  ```

## 3. 接口测试执行脚本

```bash
# 启动 user-service 服务
mvn -f user-service/pom.xml spring-boot:run

# 运行接口测试
mvn -f user-service/pom.xml test -Dtest=UserServiceApiTest
```

## 4. 测试数据准备

### 4.1 测试数据 SQL

```sql
-- 创建测试用户
INSERT INTO `user` (`id`, `username`, `password`, `email`, `phone`, `status`, `created_at`, `updated_at`, `deleted`, `created_by`, `updated_by`) 
VALUES 
(1, 'testuser', '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', 'test@example.com', '13800138000', 1, NOW(), NOW(), 0, 1, 1),
(2, 'admin', '$2a$10$EixZaYVK1fsbw1ZfbX3OXePaWxn96p36WQoeG6Lruj3vjPGga31lW', 'admin@example.com', '13900139000', 1, NOW(), NOW(), 0, 1, 1);

-- 创建测试角色
INSERT INTO `role` (`id`, `name`, `description`, `created_at`, `updated_at`, `deleted`, `created_by`, `updated_by`) 
VALUES 
(1, 'admin', '管理员角色', NOW(), NOW(), 0, 1, 1),
(2, 'user', '普通用户角色', NOW(), NOW(), 0, 1, 1);

-- 分配角色
INSERT INTO `user_role` (`user_id`, `role_id`) 
VALUES 
(1, 2),
(2, 1);
```

### 4.2 测试数据清理

```sql
-- 清理测试数据
DELETE FROM `user_role` WHERE `user_id` IN (1, 2);
DELETE FROM `role` WHERE `id` IN (1, 2);
DELETE FROM `user` WHERE `id` IN (1, 2);
```

## 5. 总结

本文档提供了 user-service 模块的接口测试示例，包括使用 RestAssured 进行自动化接口测试和使用 Postman 进行手动接口测试。这些测试用例覆盖了 user-service 的核心功能，如用户注册、登录、获取用户信息、更新用户信息、重置密码和登出等。

通过这些测试用例，可以确保 user-service 模块的接口正常运行，提高代码质量和系统稳定性。同时，这些测试用例也可以作为开发人员编写测试代码的参考，帮助他们更好地理解测试的方法和技巧。

在实际开发中，应该根据具体的业务需求和系统架构，适当调整和扩展测试用例，确保测试的全面性和有效性。