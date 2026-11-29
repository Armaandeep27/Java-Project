FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
RUN mvn -B package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/fulcrum-2.0.0.jar /app/fulcrum.jar
ENV SERVER_ADDRESS=0.0.0.0
USER 10001
ENTRYPOINT ["java","-jar","/app/fulcrum.jar"]
