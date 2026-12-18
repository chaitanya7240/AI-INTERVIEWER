FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml ./
COPY src ./src
RUN mvn -B package

FROM eclipse-temurin:21-jre
WORKDIR /app
ENV SERVER_ADDRESS=0.0.0.0 PREPHIRE_OPEN_BROWSER=false
COPY --from=build /app/target/prephire-1.0.0.jar ./prephire.jar
EXPOSE 8080
CMD ["java", "-jar", "prephire.jar"]
