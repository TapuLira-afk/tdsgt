FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app

COPY microservices/pom.xml .
COPY microservices/common          ./common
COPY microservices/tickets-service ./tickets-service

RUN mvn -B -pl tickets-service -am clean package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app

COPY --from=build /app/tickets-service/target/app.jar app.jar

EXPOSE 8081
COPY microservices/tickets-service/entrypoint.sh entrypoint.sh
RUN chmod +x entrypoint.sh
ENTRYPOINT ["./entrypoint.sh"]