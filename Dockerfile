# Build stage
FROM gradle:8.5-jdk17 AS build
COPY --chown=gradle:gradle . /home/gradle/src
WORKDIR /home/gradle/src
RUN gradle shadowJar --no-daemon && ls -R build/libs

# Run stage
FROM eclipse-temurin:17-jre-alpine
EXPOSE 8084
RUN mkdir /app
COPY --from=build /home/gradle/src/build/libs/*.jar /app/sekrtaria.jar
ENTRYPOINT ["java", "-jar", "/app/sekrtaria.jar"]
