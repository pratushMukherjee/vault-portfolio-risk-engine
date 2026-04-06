# Vault -- Project Plan

## Phase 1: Setup
- Initialize Spring Boot project with Maven
- Configure dependencies (Spring Security, JPA, H2, JWT, Resilience4j)
- Set up application configuration (application.yml)

## Phase 2: Core Domain
- Define JPA entities (User, Portfolio, Asset, Position, Trade)
- Create repository interfaces with Spring Data JPA
- Define DTOs for request/response contracts
- Seed database with sample data

## Phase 3: Risk Engine
- Implement parametric Value-at-Risk (VaR) calculation
- Implement Sharpe Ratio calculation
- Implement portfolio volatility (weighted std dev)
- Implement Monte Carlo simulation with geometric Brownian motion
- All calculations use BigDecimal with DECIMAL128 precision

## Phase 4: Authentication & Security
- Implement JWT token provider (HMAC-SHA256)
- Create authentication filter (OncePerRequestFilter)
- Configure Spring Security (stateless sessions, permit auth endpoints)
- Implement registration and login flows

## Phase 5: API Layer
- AuthController (register, login)
- PortfolioController (CRUD)
- TradeController (execute trades, update positions)
- RiskController (generate risk reports)
- Global exception handling with ControllerAdvice

## Phase 6: Resilience
- Circuit breaker on PricingService (external API simulation)
- Retry pattern with configurable attempts
- Fallback to cached prices when circuit opens

## Phase 7: Tests
- Context load test
- Controller integration tests with MockMvc
- Service layer tests (risk calculations, trade execution)
- Security tests (JWT generation/validation)
- Minimum 12 tests with meaningful assertions

## Phase 8: Documentation
- README with architecture diagram and API docs
- CLAUDE.md with build/run instructions
- Project plan document
