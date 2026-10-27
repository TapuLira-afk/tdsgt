FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

COPY microservices/pom.xml .
COPY microservices/common             ./common
COPY microservices/decisiones-service ./decisiones-service

RUN mvn -B -pl decisiones-service -am clean package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /app/decisiones-service/target/app.jar app.jar

EXPOSE 8082
COPY microservices/decisiones-service/entrypoint.sh entrypoint.sh
RUN chmod +x entrypoint.sh
ENTRYPOINT ["./entrypoint.sh"]