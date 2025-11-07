# Multi-stage Dockerfile for the Spring Boot app
# Build stage: use Maven to build the project (uses the included mvnw)
FROM maven:3.8.8-eclipse-temurin-21 AS build
WORKDIR /workspace
# Copy maven wrapper and pom first to leverage cache
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw
# Copy source and build
COPY src ./src
# Use the Maven binary already available in the Maven base image to build.
# Running `mvn` avoids potential mvnw/.mvn issues inside the container.
RUN mvn -B -DskipTests package

# Runtime stage: smaller JRE image
FROM eclipse-temurin:21-jre-jammy
# Install curl for healthcheck (keeps image reasonably small)
RUN apt-get update \
  && apt-get install -y --no-install-recommends curl \
  && rm -rf /var/lib/apt/lists/*

# Copy jar from build stage
WORKDIR /app
ARG JAR_FILE=target/*.jar
COPY --from=build /workspace/target/*.jar /app/app.jar

# Expose the internal port your Spring Boot app listens on
EXPOSE 8081

# Simple healthcheck (optional, useful in Docker Compose)
HEALTHCHECK --interval=30s --timeout=10s --start-period=10s --retries=3 \
  CMD curl -f http://localhost:8081/actuator/health || exit 1

ENV JAVA_OPTS=""
ENTRYPOINT ["sh","-c","exec java $JAVA_OPTS -jar /app/app.jar"]
