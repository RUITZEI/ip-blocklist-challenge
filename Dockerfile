# Stage 1: Build the application
FROM eclipse-temurin:22-jdk-alpine AS builder

WORKDIR /app

# Copy gradle wrapper and configuration files first (better layer caching)
COPY gradle gradle
COPY gradlew .
COPY build.gradle.kts .
COPY settings.gradle.kts .
COPY gradle.properties* ./

# Make gradlew executable
RUN chmod +x ./gradlew

# Download dependencies (this layer will be cached)
RUN ./gradlew dependencies --no-daemon || true

# Copy source code
COPY src src

# Build the application
RUN ./gradlew buildFatJar

# Stage 2: Create lightweight runtime image
FROM eclipse-temurin:22-jre-alpine

WORKDIR /app

# Copy the built fat JAR from builder stage
COPY --from=builder /app/build/libs/*-all.jar /app/app.jar

# Expose port (Railway will set PORT env var)
EXPOSE 8080
ENV PORT=8080
ENV KTOR_DATABASE_EMBEDDED=false

# Run the application
CMD ["java", "-jar", "/app/app.jar"]