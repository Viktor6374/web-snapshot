FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY pom.xml .
COPY libs libs
COPY services services
COPY mvnw .
COPY .mvn .mvn

RUN chmod +x mvnw \
    && ./mvnw -pl services/snapshot-service -am package -DskipTests -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

COPY --from=build /app/services/snapshot-service/target/snapshot-service-*.jar app.jar

EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]
