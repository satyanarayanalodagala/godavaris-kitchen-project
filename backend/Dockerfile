# Stage 1: Build executable Spring Boot JAR with Maven wrapper
FROM eclipse-temurin:21-jdk-jammy AS builder
WORKDIR /app

COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

COPY src src
RUN ./mvnw package -DskipTests -B

# Stage 2: Minimal JRE runtime image
FROM eclipse-temurin:21-jre-jammy
WORKDIR /app

RUN groupadd --system appgroup && useradd --system --gid appgroup appuser
RUN mkdir -p /app/uploads/profile-pictures /app/uploads/review-images && chown -R appuser:appgroup /app

COPY --from=builder /app/target/*.jar app.jar
USER appuser

EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/app.jar"]