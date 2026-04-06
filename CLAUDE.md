# Vault -- Real-Time Portfolio Risk Engine

## Build & Run
export PATH=/tmp/apache-maven-3.9.6/bin:$PATH  # if mvn not in PATH
mvn clean install
mvn spring-boot:run

## Test
mvn test

## Key Architecture Decisions
- H2 embedded DB for portability; schema is PostgreSQL-compatible
- JWT auth with stateless sessions
- BigDecimal for all financial calculations
- Circuit breaker pattern for external service resilience
