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

## Services

| Service | Port | Description |
|---|---|---|
| config-server | 8888 | Centralised configuration |
| eureka-server | 8761 | Service registry |
| api-gateway | 8080 | Single entry point |

_More services are added as the project progresses._

## Run

```bash
./mvnw clean package -DskipTests
docker compose up -d --build
```
