# ReMall Spring Boot Backend

This is the backend for the ReMall project, built with Spring Boot 3.2.5.

## Project Structure

- `src/main/java/com/remall`
  - `RemallApplication.java`: Main entry point.
  - `common`: Common utilities and components.
    - `result`: Standardized API response wrappers (`Result`, `ResultCode`).
    - `exception`: Global exception handling.
  - `controller`: API controllers.
  - `service`: Business logic interfaces and implementations.
  - `entity`: Entity classes (JPA/MyBatis).
  - `mapper` / `repository`: Data access layer.
  - `dto`: Data Transfer Objects.
  - `config`: Configuration classes.

## Getting Started

### Prerequisites

- Java 21
- Maven

### Running the Application

```bash
mvn spring-boot:run
```

The application will start on port 8080.
Navigate to `http://localhost:8080/test/hello` to verify the installation.

### API Documentation

Knife4j (Swagger) is enabled. Once running, access the documentation at:
`http://localhost:8080/doc.html` (for Knife4j UI)
or standard Swagger UI if configured differently.
