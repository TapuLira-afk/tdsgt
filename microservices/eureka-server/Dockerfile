# syntax=docker/dockerfile:1.7
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

COPY microservices/pom.xml .
COPY microservices/common             ./common
COPY microservices/eureka-server      ./eureka-server
COPY microservices/tickets-service    ./tickets-service
COPY microservices/decisiones-service ./decisiones-service

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -pl eureka-server -am clean package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/eureka-server/target/app.jar app.jar
EXPOSE 8761
ENTRYPOINT ["java","-jar","app.jar"]