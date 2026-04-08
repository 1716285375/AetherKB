FROM eclipse-temurin:21-jre

WORKDIR /app

COPY target/task-service.jar app.jar

ENV SERVER_PORT=8083
ENV SPRING_PROFILES_ACTIVE=prod

EXPOSE 8083

ENTRYPOINT ["java", "-jar", "app.jar"]
