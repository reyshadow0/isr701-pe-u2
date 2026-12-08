# resource-service: Dockerfile multi-stage (etapa 1 compila, etapa 2 solo ejecuta).

# ---- Etapa 1: compilar con Maven y el JDK ----
FROM maven:3.9.16-eclipse-temurin-21-alpine AS builder
WORKDIR /build
# Primero solo el pom.xml: si no cambian las dependencias, Docker reutiliza esta capa (caché).
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
# Después el código: cambiar una línea del código solo rehace desde aquí.
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---- Etapa 2: solo el JRE y el .jar (sin Maven, sin JDK, sin código fuente) ----
FROM eclipse-temurin:21.0.13.1_2-jre-alpine
WORKDIR /app
# Usuario sin privilegios: el proceso no corre como root.
RUN addgroup -S app && adduser -S app -G app
COPY --from=builder --chown=app:app /build/target/app.jar app.jar
USER app
EXPOSE 8002
# Docker pregunta cada 10 s si el servicio está sano (incluye la conexión a la BD).
# Mientras arranca (start-period) pregunta cada 1 s, para medir el arranque en B1 con más precisión.
HEALTHCHECK --interval=10s --timeout=3s --start-period=90s --start-interval=1s --retries=3 \
  CMD wget -q -O /dev/null http://127.0.0.1:8002/actuator/health || exit 1
# Forma exec: java es el proceso 1 y recibe las señales de docker stop.
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
