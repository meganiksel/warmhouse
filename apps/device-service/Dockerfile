# Stage 1: Build
FROM gradle:8.5-jdk17 AS build
WORKDIR /app

COPY build.gradle.kts .
COPY settings.gradle.kts .
COPY gradle.properties .
COPY src src

RUN gradle buildFatJar --no-daemon

# Stage 2: Run
FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /app/build/libs/*-all.jar app.jar

EXPOSE 8083

CMD ["java", "-jar", "app.jar"]
