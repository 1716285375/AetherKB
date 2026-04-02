# 构建阶段
FROM maven:3.9-eclipse-temurin-25 AS builder

WORKDIR /build

# 复制并安装根 POM 到本地仓库
COPY pom.xml /pom.xml
RUN mvn install -f /pom.xml -DskipTests -N

# 复制 common模块并安装到本地仓库
COPY common/pom.xml /common/pom.xml
COPY common/src /common/src
RUN mvn clean install -f /common/pom.xml -DskipTests

# 复制服务 pom.xml 和源代码并编译（自动下载依赖）
COPY conversation-service/pom.xml /conversation-service/pom.xml
COPY conversation-service/src /conversation-service/src
# 使用-e 显示详细错误信息，使用-X 显示调试信息
RUN mvn clean package -DskipTests -e -f /conversation-service/pom.xml

# 运行阶段
FROM eclipse-temurin:25

WORKDIR /app

COPY --from=builder /conversation-service/target/conversation-service.jar app.jar

EXPOSE 8085

ENTRYPOINT ["java", "-jar", "app.jar"]