# user-service 技术栈与依赖

## 技术栈

- **框架**：Spring Boot 4.0.5
- **安全**：Spring Security、JWT
- **数据访问**：MyBatis-Plus
- **缓存**：Redis
- **数据库**：MySQL
- **工具**：Lombok、MapStruct

## 依赖管理

### 核心依赖

| 依赖 | 版本 | 用途 |
|------|------|------|
| spring-boot-starter-web | 4.0.5 | Web 支持 |
| spring-boot-starter-security | 4.0.5 | 安全框架 |
| mybatis-plus-boot-starter | 3.5.16 | ORM 框架 |
| spring-boot-starter-data-redis | 4.0.5 | Redis 支持 |
| jjwt | 0.12.6 | JWT 实现 |
| mysql-connector-j | 9.6.0 | MySQL 驱动 |
| lombok | 1.18.44 | 代码简化 |
| mapstruct | 1.6.3 | 对象映射 |

### 依赖配置

```xml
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
```