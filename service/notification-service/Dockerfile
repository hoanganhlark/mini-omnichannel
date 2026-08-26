# syntax=docker/dockerfile:1.7

FROM maven:3.9.9-eclipse-temurin-21-alpine AS build

WORKDIR /workspace

COPY pom.xml .
COPY common-core common-core
COPY notification-service notification-service

RUN --mount=type=cache,target=/root/.m2 mvn -N install
RUN --mount=type=cache,target=/root/.m2 mvn -f common-core/common-web/pom.xml -DskipTests install
RUN --mount=type=cache,target=/root/.m2 mvn -f common-core/common-security/pom.xml -DskipTests install
RUN --mount=type=cache,target=/root/.m2 mvn -f common-core/common-kafka/pom.xml -DskipTests install
RUN --mount=type=cache,target=/root/.m2 mvn -f notification-service/pom.xml -DskipTests package

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /workspace/notification-service/target/notification-*.jar app.jar

RUN addgroup -S app && adduser -S app -G app

USER app

EXPOSE 8092

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
