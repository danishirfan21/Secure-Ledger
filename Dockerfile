# syntax=docker/dockerfile:1

FROM maven:3.9.9-eclipse-temurin-17 AS build
WORKDIR /workspace

COPY pom.xml .
RUN mvn -q -DskipTests dependency:go-offline

COPY src ./src
RUN mvn -q clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app

RUN addgroup --system secureledger && adduser --system --ingroup secureledger secureledger
COPY --from=build /workspace/target/secureledger-api-0.0.1-SNAPSHOT.jar app.jar
RUN chown secureledger:secureledger app.jar

USER secureledger
EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
