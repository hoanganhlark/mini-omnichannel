FROM maven:3.9.9-eclipse-temurin-21-alpine AS build

WORKDIR /workspace

COPY pom.xml .
COPY common-core common-core
COPY stock-service stock-service

RUN mvn -f common-core/common-web/pom.xml -DskipTests install
RUN mvn -f common-core/common-security/pom.xml -DskipTests install
RUN mvn -f common-core/common-kafka/pom.xml -DskipTests install
RUN mvn -f stock-service/pom.xml -DskipTests package

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=build /workspace/stock-service/target/stock-*.jar app.jar

EXPOSE 8091

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
