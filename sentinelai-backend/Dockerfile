# syntax=docker/dockerfile:1
# Multi-stage production build for SentinelAI Backend (Spring Boot 3 / Java 21 LTS)

# --- Stage 1: Build Application JAR ---
FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder

WORKDIR /app

# Cache dependencies by copying pom.xml first
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy application source code and compile production JAR
COPY src ./src
RUN mvn clean package -DskipTests -B

# --- Stage 2: Production Distroless Runtime ---
FROM eclipse-temurin:21-jre-alpine AS runner

# Create dedicated non-root application user and group for security
RUN addgroup -S sentinel && adduser -S sentinel -G sentinel

WORKDIR /app

# Copy executable jar from builder stage
COPY --from=builder /app/target/sentinelai-backend-*.jar app.jar
RUN chown sentinel:sentinel app.jar

# Install curl for container health check
RUN apk --no-cache add curl

# Run as non-privileged user
USER sentinel:sentinel

# Standard application port
EXPOSE 8080

# Configure production JVM memory and optimization flags
ENV JAVA_OPTS="-XX:+UseG1GC -XX:MaxRAMPercentage=75.0 -XX:+ExitOnOutOfMemoryError -Djava.security.egd=file:/dev/./urandom"
ENV SPRING_PROFILES_ACTIVE=prod

# Container healthcheck using Spring Boot Actuator
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD curl -f http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
