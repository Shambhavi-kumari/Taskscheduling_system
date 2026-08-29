# ── Stage 1: Build the application using Maven ─────────────────────
FROM maven:3.9-amazoncorretto-17 AS build

WORKDIR /app

# Copy the pom.xml and source code
COPY pom.xml .
COPY src ./src

# Package the application (skip tests to speed up the build)
RUN mvn clean package -DskipTests

# ── Stage 2: Run the application using a lightweight JDK image ────
FROM amazoncorretto:17

WORKDIR /app

# Copy the packaged jar from the build stage
COPY --from=build /app/target/task-scheduling-system-1.0.0.jar app.jar

# Expose the default Spring Boot port
EXPOSE 8080

# Run the jar file
ENTRYPOINT ["java", "-jar", "app.jar"]
