# notification-service: Dockerfile multi-stage (etapa 1 compila, etapa 2 solo ejecuta).

# ---- Etapa 1: compilar ----
FROM maven:3.9.16-eclipse-temurin-21-alpine AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- Etapa 2: ejecutar ----
FROM eclipse-temurin:21.0.13.1_2-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=builder --chown=app:app /build/target/app.jar app.jar
USER app
EXPOSE 8003
HEALTHCHECK --interval=10s --timeout=3s --start-period=90s --start-interval=1s --retries=3 \
  CMD wget -q -O /dev/null http://127.0.0.1:8003/actuator/health || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
