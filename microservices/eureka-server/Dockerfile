# ===== Build =====
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

# Copia el POM padre desde microservices/ a la raíz del workdir
COPY microservices/pom.xml .

# Copia el módulo con el MISMO nombre con el que el POM padre lo declara
COPY microservices/eureka-server ./eureka-server

RUN mvn -B -pl eureka-server -am clean package -DskipTests

# ===== Runtime =====
FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /app/eureka-server/target/app.jar app.jar

EXPOSE 8761
ENTRYPOINT ["java","-jar","app.jar"]