# 构建阶段
FROM maven:3.9-eclipse-temurin-21 AS builder

WORKDIR /build

# 复制并安装根 POM 到本地仓库
COPY pom.xml /pom.xml
RUN mvn install -f /pom.xml -DskipTests -N

# 复制 common模块并安装到本地仓库
COPY common/pom.xml /common/pom.xml
COPY common/src /common/src
RUN mvn clean install -f /common/pom.xml -DskipTests

# 复制服务 pom.xml 和源代码并编译（自动下载依赖）
# 使用 -Dmaven.test.skip=true 完全跳过测试代码的编译和打包
COPY user-service/pom.xml /user-service/pom.xml
COPY user-service/src /user-service/src
# 先编译主代码，如果失败会显示详细错误
RUN mvn clean package -Dmaven.test.skip=true -e -f /user-service/pom.xml

# 运行阶段
FROM eclipse-temurin:21

WORKDIR /app

# 复制 Spring Boot repackage 后的可执行 JAR（排除 sources.jar）
COPY --from=builder /user-service/target/user-service-[0-9]*.jar app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]