FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /workspace

COPY pom.xml .
COPY src ./src

RUN mvn -DskipTests package

FROM eclipse-temurin:21-jre

WORKDIR /app

ENV PORT=3001
ENV SQLITE_DB_PATH=/var/data/database.db

RUN mkdir -p /var/data

COPY --from=build /workspace/target/token-tracker-api-0.0.1-SNAPSHOT.jar /app/app.jar

EXPOSE 3001

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
