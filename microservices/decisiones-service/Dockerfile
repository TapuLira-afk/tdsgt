# ===== Etapa 1: build =====
FROM maven:3.9.9-eclipse-temurin-25 AS build
WORKDIR /app

# Copia el parent y los módulos que necesita decisiones-service
COPY pom.xml .
COPY common ./common
COPY decisiones-service ./decisiones-service

# Compila solo decisiones-service (y sus deps del reactor)
RUN ./mvnw -pl decisiones-service -am clean package -DskipTests

# ===== Etapa 2: runtime =====
FROM eclipse-temurin:25-jre
WORKDIR /app

# ⚠️ AQUÍ está la clave: --from=build
COPY --from=build /app/decisiones-service/target/app.jar app.jar

EXPOSE 8082

COPY decisiones-service/entrypoint.sh entrypoint.sh
RUN chmod +x entrypoint.sh

ENTRYPOINT ["./entrypoint.sh"]