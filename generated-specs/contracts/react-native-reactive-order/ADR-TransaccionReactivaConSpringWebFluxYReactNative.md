# ADR 001: Architecture Decisions for Transacción Reactiva con Spring WebFlux y React Native

## Status
Accepted

## Context
Project requiring structured implementation matching Gherkin specification.

## Decisions
- **Architecture Style**: Monolith Architecture (MVC / Monolithic) (monolith)
- **Primary Backend Language**: java
- **Backend Framework**: spring-boot (Java 21 (Spring Boot 4.2))
- **ORM / Persistence**: hibernate (Spring Data JPA / Hibernate (Spring Boot BOM))
- **Validation**: jakarta-validation (jakarta.validation:jakarta.validation-api:3.1.0)
- **Authentication**: jwt-bcrypt (bcrypt cost factor 12, JWT TTL 3600s)
- **Backend Testing Framework**: junit (org.junit.jupiter:junit-jupiter (BOM))
- **Frontend Framework**: react-native
- **Frontend Language**: javascript
- **Frontend Bundler**: vite
- **Frontend Unit Testing**: vitest
- **Frontend E2E Testing**: cypress

## Prohibited Layer Dependencies
Domain core must NOT import:
- `direct SQL string interpolation`
- `global state mutation`
- `org.springframework.*`
- `java.sql.Statement without PreparedStatement`
