FROM eclipse-temurin:22-jdk-alpine AS builder

WORKDIR /app

COPY gradle gradle
COPY gradlew .
COPY build.gradle.kts .
COPY settings.gradle.kts .
COPY gradle.properties* ./

RUN chmod +x ./gradlew

RUN ./gradlew dependencies --no-daemon || true

COPY src src

RUN ./gradlew buildFatJar

FROM eclipse-temurin:22-jre-alpine

WORKDIR /app

COPY --from=builder /app/build/libs/*-all.jar /app/app.jar

EXPOSE 8080
ENV PORT=8080
ENV KTOR_DATABASE_EMBEDDED=false

CMD ["java", "-jar", "/app/app.jar"]