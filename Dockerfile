# Этап сборки: Maven и JDK 17 собирают fat-jar (как mvn package локально).
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

# Этап запуска: только JRE, без Maven и исходников — образ меньше.
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/binance-avg-price-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]