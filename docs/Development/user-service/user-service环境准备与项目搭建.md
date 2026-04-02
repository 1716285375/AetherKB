# user-service 环境准备与项目搭建

## 1. 环境准备

### 1.1 开发环境
- **JDK**: 25
- **Maven**: 3.9.0+
- **IDE**: IntelliJ IDEA 或 Eclipse
- **数据库**: MySQL 8.0+
- **Redis**: 7.0+

### 1.2 依赖项
- Spring Boot 4.0.5
- Spring Security
- MyBatis-Plus 3.5.16
- Redis
- JWT
- Lombok
- MapStruct

## 2. 项目搭建

### 2.1 创建模块
1. 在父项目 `AetherKB` 下创建 `user-service` 模块
2. 选择 Maven 项目，使用 Spring Boot 脚手架
3. 配置模块基本信息：
   - Group: `com.aetherkb`
   - Artifact: `user-service`
   - Version: `1.0.0-SNAPSHOT`

### 2.2 目录结构
```
user-service/
├── src/
│   ├── main/
│   │   ├── java/com/aetherkb/user/
│   │   │   ├── controller/     # 控制器层
│   │   │   ├── service/        # 服务层
│   │   │   ├── mapper/         # 数据访问层
│   │   │   ├── dto/            # 数据传输对象
│   │   │   ├── entity/         # 实体类
│   │   │   ├── vo/             # 视图对象
│   │   │   ├── config/         # 配置类
│   │   │   ├── utils/          # 工具类
│   │   │   └── exception/      # 异常处理
│   │   └── resources/
│   │       ├── application.yml # 应用配置
│   │       └── mapper/         # MyBatis XML 映射文件
│   └── test/                   # 测试代码
└── pom.xml                     # Maven 配置
```

### 2.3 初始化项目
1. 配置 `pom.xml` 文件，添加必要的依赖
2. 创建主应用类 `UserServiceApplication.java`
3. 配置 `application.yml` 文件，设置数据库连接、Redis 连接等
4. 初始化 Git 版本控制

## 3. 数据库准备

### 3.1 创建数据库
1. 登录 MySQL 数据库
2. 创建数据库：`CREATE DATABASE aetherkb CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;`
3. 创建用户并授权：
   ```sql
   CREATE USER 'aetherkb'@'%' IDENTIFIED BY 'password';
   GRANT ALL PRIVILEGES ON aetherkb.* TO 'aetherkb'@'%';
   FLUSH PRIVILEGES;
   ```

### 3.2 初始化表结构
1. 执行 SQL 脚本创建表结构
2. 或者使用 MyBatis-Plus 的代码生成器生成表结构
3. 初始化基础数据（如默认角色）

## 4. 项目配置

### 4.1 应用配置
在 `application.yml` 中配置：
- 服务器端口
- 数据库连接信息
- Redis 连接信息
- JWT 配置
- 日志配置

### 4.2 开发工具配置
- IDE 配置：代码格式化、代码检查等
- Maven 配置：镜像源、构建参数等
- Git 配置：提交规范、分支管理等

## 5. 启动项目

1. 编译项目：`mvn clean compile`
2. 运行项目：`mvn spring-boot:run`
3. 验证项目是否正常启动
4. 访问健康检查端点：`http://localhost:8081/actuator/health`