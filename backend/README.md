# Godavari's Kitchen Backend (Local Dev)

Spring Boot (`3.4.6`) backend for **Godavari's Kitchen** using **Java 21**, **Spring Security (JWT)**, **Spring Data JPA**, and **MySQL**.

## Tech Stack
- Java 21, Maven (`./mvnw` / `mvnw.cmd`)
- Spring Boot 3.4.6 (Web, Data JPA, Validation, Security, Actuator, Mail)
- MySQL 8
- Springdoc OpenAPI / Swagger UI

## Project Structure (`com.godavariskitchen`)
- `config` — Security, CORS, OpenAPI configuration
- `controller` — REST endpoints
- `dto` (`common`, `request`, `response`) — Request and response DTOs
- `entity` & `enums` — JPA entities and enums
- `repository` — Spring Data JPA repositories
- `service` & `service.impl` — Business logic
- `mapper` — Entity/DTO mappers
- `security` — JWT filter and security handlers
- `exception` — Global exception handling
- `util` — Utility helpers

## Local Run & Test
- Run app: `./mvnw spring-boot:run` (or `mvnw.cmd spring-boot:run` on Windows)
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- Health check: `GET http://localhost:8080/actuator/health`
- Run tests: `./mvnw test`