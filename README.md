# Achat — Microservices Architecture with Spring Cloud

Purchasing management application (products, stock, suppliers, invoices, payments, operators)
built as a Spring Cloud microservices architecture, with resilience, monitoring and CQRS.

## Stack

| Concern | Technology |
|---|---|
| Framework | Spring Boot 3.5, Spring Cloud 2025.0, Java 21 |
| Configuration | Spring Cloud Config Server (native, `config-repo/`) |
| Discovery | Netflix Eureka |
| Routing | Spring Cloud Gateway |
| Communication | REST + OpenFeign, Spring Cloud LoadBalancer |
| Resilience | Resilience4j (Retry, RateLimiter, CircuitBreaker, TimeLimiter) |
| Persistence | MySQL — one database per service, Flyway |
| CQRS / Event sourcing | Axon Framework 4 + Axon Server |
| Observability | Micrometer, Prometheus, Grafana, Zipkin |
| API docs | Swagger (springdoc-openapi) |

## Services and URLs

| Component | URL | Notes |
|---|---|---|
| API Gateway | http://localhost:8080 | Single entry point (`/api/**`) |
| Swagger UI (all services) | http://localhost:8080/swagger-ui.html | Aggregated by the gateway |
| Eureka dashboard | http://localhost:8761 | Registered instances |
| Config Server | http://localhost:8888/api-gateway/default | Serves `config-repo/` |
| Zipkin | http://localhost:9411 | Distributed traces |
| Prometheus | http://localhost:9090/targets | Instances discovered through Eureka |
| Grafana | http://localhost:3000 | admin / admin |
| Axon Server | http://localhost:8024 | Events and commands (CQRS) |
| MySQL | localhost:3307 | One database per service |

## Business services

| Service | Internal port | Replicas | Gateway paths | Database | Calls |
|---|---|---|---|---|---|
| product-service | 8081 | 2 | `/api/produits`, `/api/categories-produits` | product_db | stock-service (Feign) |
| stock-service | 8083 | 2 | `/api/stocks` | stock_db | � |

Every response carries an `X-Instance` header with the instance that served it.

## Project structure

```
config-repo/        centralised configuration (one file per service + shared application.yml)
config-server/      Spring Cloud Config Server
eureka-server/      Netflix Eureka registry
api-gateway/        Spring Cloud Gateway (routes, CORS, fallback, Swagger aggregation)
product-service/    products + categories, Feign client to stock-service
stock-service/      stock inventory
monitoring/         Prometheus scrape config, Grafana provisioning
mysql/init.sql      creates one database per service
docker-compose.yml  full stack
```

## Run

Requirements: Java 21, Docker Desktop.

```bash
cp .env.example .env              # first time only
./mvnw clean package -DskipTests  # build the jars
docker compose up -d --build      # start everything
```

Startup order is handled by health checks: Eureka, then Config Server, then the other services.
