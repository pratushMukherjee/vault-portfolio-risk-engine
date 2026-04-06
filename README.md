# Vault -- Real-Time Portfolio Risk Engine

A production-quality portfolio risk management system built with Java Spring Boot, designed for an investment bank context. Manages investment portfolios, executes trades, and calculates institutional-grade risk metrics including Value-at-Risk, Sharpe Ratio, and Monte Carlo simulation.

## Architecture

```
                         +-------------------+
                         |     Client        |
                         | (REST API calls)  |
                         +--------+----------+
                                  |
                                  v
                    +-------------+-------------+
                    |     Spring Security       |
                    |  JWT Authentication Filter |
                    +-------------+-------------+
                                  |
              +-------------------+-------------------+
              |                   |                   |
              v                   v                   v
     +--------+------+  +--------+--------+  +-------+-------+
     |AuthController  |  |PortfolioController| |RiskController |
     |POST /api/auth/*|  |CRUD /api/portfolios| |GET .../risk  |
     +--------+------+  +--------+--------+  +-------+-------+
              |                   |                   |
              v                   v                   v
     +--------+------+  +--------+--------+  +-------+-----------+
     | AuthService   |  |PortfolioService |  |RiskCalculation    |
     |               |  | TradeService    |  |  Service          |
     +--------+------+  +--------+--------+  |  - VaR            |
              |                   |          |  - Sharpe Ratio    |
              |                   |          |  - Monte Carlo     |
              |                   |          +-------+-----------+
              v                   v                  |
     +--------+-------------------+--------+         |
     |         Spring Data JPA             |         |
     |  UserRepo | PortfolioRepo | AssetRepo         |
     |  PositionRepo | TradeRepo           |         |
     +--------+-------------------+--------+         |
              |                                      |
              v                                      v
     +--------+----------+              +------------+--------+
     |   H2 Database     |              |  PricingService     |
     |   (Embedded)      |              |  +CircuitBreaker    |
     +-------------------+              |  +Retry             |
                                        +---------------------+
                                                 |
                                                 v
                                        +--------+----------+
                                        | External API      |
                                        | (Simulated)       |
                                        +-------------------+
```

## Tech Stack

- **Language**: Java 17
- **Framework**: Spring Boot 3.2.0
- **Security**: Spring Security + JWT (HMAC-SHA256)
- **Persistence**: Spring Data JPA + H2 (production-ready schema)
- **Resilience**: Resilience4j (circuit breaker + retry)
- **Testing**: JUnit 5 + MockMvc
- **Build**: Maven

## Prerequisites

- Java 17 JDK
- Apache Maven 3.6+

## Setup & Run

```bash
# Clone and navigate to project
cd vault/

# Build the project
export PATH=/tmp/apache-maven-3.9.6/bin:$PATH   # if mvn not in PATH
mvn clean install

# Run the application
mvn spring-boot:run

# Application starts on http://localhost:8080
# H2 Console available at http://localhost:8080/h2-console
```

## Run Tests

```bash
mvn test
```

## API Documentation

### Authentication

#### Register
```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"username": "john", "password": "secret123", "role": "TRADER"}'
```
Response:
```json
{
  "token": "eyJhbGciOi...",
  "username": "john",
  "role": "TRADER"
}
```

#### Login
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username": "trader", "password": "password"}'
```

### Portfolios

#### Create Portfolio
```bash
curl -X POST http://localhost:8080/api/portfolios \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name": "My Growth Fund"}'
```

#### List Portfolios
```bash
curl http://localhost:8080/api/portfolios \
  -H "Authorization: Bearer <token>"
```

#### Get Portfolio by ID
```bash
curl http://localhost:8080/api/portfolios/1 \
  -H "Authorization: Bearer <token>"
```

#### Update Portfolio
```bash
curl -X PUT http://localhost:8080/api/portfolios/1 \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"name": "Renamed Fund"}'
```

#### Delete Portfolio
```bash
curl -X DELETE http://localhost:8080/api/portfolios/1 \
  -H "Authorization: Bearer <token>"
```

### Trades

#### Execute Trade
```bash
curl -X POST http://localhost:8080/api/portfolios/1/trades \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{"symbol": "AAPL", "tradeType": "BUY", "quantity": 100, "price": 175.50}'
```

#### List Trades
```bash
curl http://localhost:8080/api/portfolios/1/trades \
  -H "Authorization: Bearer <token>"
```

### Risk Analytics

#### Get Risk Report
```bash
curl http://localhost:8080/api/portfolios/1/risk \
  -H "Authorization: Bearer <token>"
```
Response:
```json
{
  "portfolioId": 1,
  "portfolioName": "Growth Portfolio",
  "portfolioValue": 53475.0000,
  "valueAtRisk": 3512.4500,
  "confidenceLevel": 0.95,
  "holdingPeriodDays": 10,
  "sharpeRatio": 0.4521,
  "portfolioVolatility": 0.2134,
  "monteCarloSimulation": {
    "numSimulations": 10000,
    "numDays": 252,
    "mean": 57823.1200,
    "median": 56100.4500,
    "percentile5": 35200.8900,
    "percentile95": 85400.2300,
    "min": 18500.1200,
    "max": 152000.9800
  }
}
```

## Database Schema

| Table      | Description                                      |
|------------|--------------------------------------------------|
| users      | User accounts with BCrypt-hashed passwords       |
| portfolios | Named portfolios belonging to users              |
| assets     | Tradeable instruments (equities and bonds)       |
| positions  | Current holdings (quantity + average cost basis)  |
| trades     | Historical trade execution log                   |

## Seed Data

The application starts with sample data:
- 2 users: `admin` / `trader` (password: `password`)
- 5 assets: AAPL, GOOGL, MSFT, AMZN, US-BOND-10Y
- 2 portfolios with 6 positions and 8 historical trades

## Risk Metrics

- **Value-at-Risk (VaR)**: Parametric VaR using z-score, portfolio volatility, and square root of holding period
- **Sharpe Ratio**: Risk-adjusted return metric = (portfolio return - risk free rate) / portfolio volatility
- **Portfolio Volatility**: Weighted standard deviation assuming zero correlation (diversification benefit)
- **Monte Carlo Simulation**: Geometric Brownian motion with 10,000 paths over 252 trading days. Returns mean, median, percentiles, min, and max of terminal values
