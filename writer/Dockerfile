FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

COPY . .
RUN chmod +x gradlew

RUN ./gradlew :writer:bootJar --no-daemon

FROM eclipse-temurin:21-jre
WORKDIR /app

COPY --from=build /app/writer/build/libs/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
