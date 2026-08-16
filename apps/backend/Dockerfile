# SEMS Backend - Production Dockerfile
# Multi-stage build for optimized image size

# Build stage
FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /app

# Install Maven
RUN apk add --no-cache maven

# Copy pom.xml first for dependency caching
COPY pom.xml .

# Download dependencies
RUN mvn dependency:go-offline -B

# Copy source code
COPY src ./src

# Build the application.
# -DskipTests: unit/integration tests already run in CI; skip here for speed.
# -Djacoco.skip=true: the JaCoCo `check` gate has no coverage data when tests
#   are skipped, so it must be disabled too (otherwise the image build fails).
RUN mvn clean package -Dmaven.test.skip=true -Djacoco.skip=true -B

# Runtime stage
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Install necessary packages
RUN apk add --no-cache curl tzdata && \
    cp /usr/share/zoneinfo/Asia/Kolkata /etc/localtime && \
    echo "Asia/Kolkata" > /etc/timezone && \
    apk del tzdata

# Create non-root user for security
RUN addgroup -S sems && adduser -S sems -G sems

# Copy the built JAR from build stage
COPY --from=build /app/target/sems-backend.jar app.jar

# Set ownership to non-root user
RUN chown -R sems:sems /app

# Switch to non-root user
USER sems

# Expose the application port
EXPOSE 8080

# Health check. Actuator is served at /actuator/health (context-path is `/`,
# base-path is `/actuator`) — the `/api` prefix is only added by the gateway.
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8080/actuator/health || exit 1

# JVM options for production
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=200 -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=/app/logs"

# Entry point
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
