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
COPY chat-service/pom.xml /chat-service/pom.xml
COPY chat-service/src /chat-service/src
RUN mvn clean package -DskipTests -e -f /chat-service/pom.xml

# 运行阶段
FROM eclipse-temurin:21

WORKDIR /app

COPY --from=builder /chat-service/target/chat-service.jar app.jar

EXPOSE 8084

ENTRYPOINT ["java", "-jar", "app.jar"]