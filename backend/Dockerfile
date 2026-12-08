# Stage 1: Build Stage
FROM maven:3.9.9-eclipse-temurin-17 AS build

WORKDIR /workspace
COPY pom.xml .
COPY src ./src

RUN mvn -B -DskipTests package

# Stage 2: Runtime Stage
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app
RUN addgroup -S app && adduser -S -G app -h /app app
COPY --from=build /workspace/target/minishop.jar /app/minishop.jar
USER app

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/minishop.jar"]