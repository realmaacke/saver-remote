# --- Stage 1: Build ---
FROM eclipse-temurin:25-jdk-alpine AS builder
WORKDIR /workspace

COPY gradlew .
COPY gradle gradle
COPY build.gradle settings.gradle ./
RUN chmod +x gradlew && ./gradlew --no-daemon --version

COPY src src
RUN ./gradlew bootJar -x test --no-daemon

# --- Stage 2: Runtime ---
FROM eclipse-temurin:25-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S spring && adduser -S spring -G spring && mkdir -p /app/data && chown -R spring:spring /app

COPY --from=builder --chown=spring:spring /workspace/build/libs/saver-web-0.0.1-SNAPSHOT.jar /app/saver-web.jar

USER spring:spring
EXPOSE 8080

ENV JAVA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0"
ENV SPRING_PROFILES_ACTIVE="prod"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/saver-web.jar"]