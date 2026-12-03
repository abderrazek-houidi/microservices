# Achat â€” Microservices Architecture with Spring Cloud

Purchasing management application (products, stock, suppliers, invoices, payments, operators)
built as a Spring Cloud microservices architecture, with resilience, monitoring and CQRS.

> **How to run, stop and test everything, and what each folder contains: [docs/GUIDE.md](docs/GUIDE.md)**

## Stack

| Concern | Technology |
|---|---|
| Framework | Spring Boot 3.5, Spring Cloud 2025.0, Java 21 |
| Configuration | Spring Cloud Config Server (native, `config-repo/`) |
| Discovery | Netflix Eureka |
| Routing | Spring Cloud Gateway |
| Communication | REST + OpenFeign, Spring Cloud LoadBalancer |
| Resilience | Resilience4j (Retry, RateLimiter, CircuitBreaker, TimeLimiter) |
| Persistence | MySQL â€” one database per service, Flyway |
| CQRS / Event sourcing | Axon Framework 4 + Axon Server |
| Observability | Micrometer, Prometheus, Grafana, Zipkin |
| API docs | Swagger (springdoc-openapi) |

## Services and URLs

| Component | URL | Notes |
|---|---|---|
| API Gateway | http://localhost:8080 | Single entry point (`/api/**`), login for writes: admin / achat2026 |
| **Frontend** | http://localhost:4200 | Angular app (CRUD, search box and filters on every list) |
| **Test Lab** | http://localhost:8080/lab/ | Runs every test scenario with visual results |
| Swagger UI (all services) | http://localhost:8080/swagger-ui.html | Aggregated by the gateway |
| Eureka dashboard | http://localhost:8761 | Registered instances |
| Config Server | http://localhost:8888/api-gateway/default | Serves `config-repo/` |
| Zipkin | http://localhost:9411 | Distributed traces |
| Prometheus | http://localhost:9090/targets | Instances discovered through Eureka |
| Grafana | http://localhost:3000 | admin / admin |
| Axon Server | http://localhost:8024 | Events and commands (CQRS) |
| MySQL | localhost:3307 | One database per service |

## Business services

| Service | Port | Replicas | Gateway paths | Database | Calls (OpenFeign) |
|---|---|---|---|---|---|
| product-service | 8081 | 1 | `/api/produits`, `/api/categories-produits`, `/api/cqrs` | product_db | stock-service |
| stock-service | 8083 | 2 | `/api/stocks` | stock_db | - |
| fournisseur-service | 8084 | 1 | `/api/fournisseurs`, `/api/secteurs-activite` | fournisseur_db | - |
| facture-service | 8085 | 1 | `/api/facture` | facture_db | product-service, fournisseur-service |
| reglement-service | 8086 | 1 | `/api/reglements` | reglement_db | facture-service |
| operateur-service | 8087 | 1 | `/api/operateurs` | operateur_db | facture-service |

```
                    +----------------+
                    |  api-gateway   |
                    +-------+--------+
     +----------+-----------+-----------+-------------+--------------+
     v          v           v           v             v              v
 product --> stock     fournisseur <-- facture <-- reglement    operateur
     ^                                   |                          |
     +-----------------------------------+                          |
                                         ^--------------------------+
```

Dependencies only go one way (no cycles). Two endpoints of the original monolith moved to the
service that owns the data; the gateway keeps their old URLs so the frontend is unchanged:

| Legacy URL | Now handled by |
|---|---|
| `PUT /api/facture/assignOperateurToFacture/{op}/{facture}` | operateur-service `PUT /operateurs/{op}/factures/{facture}` |
| `GET /api/facture/pourcentageRecouvrement/{start}/{end}` | reglement-service `GET /reglements/recouvrement/{start}/{end}/pourcentage` |

Every call to another service goes through a `RemoteServices` / `StockIntegrationService` class
protected by Retry + CircuitBreaker with a fallback. Every response carries an `X-Instance` header
with the instance that served it.

## Security

The API Gateway is the single entry point, so security is enforced there
(`api-gateway/src/main/java/tn/fst/achat/gateway/security/SecurityConfig.java`, Spring Security WebFlux):

| Request | Access |
|---|---|
| `GET` / `HEAD` (lists, details, Swagger, Test Lab page, frontend) | public |
| `POST` / `PUT` / `PATCH` / `DELETE` on `/api/**` | **login required** (HTTP Basic, role ADMIN) |
| Failure injection `/api/chaos/**`, Test Lab actions `/lab-api/**` (container control) | **login required** |
| Calls between microservices (OpenFeign) | do not go through the gateway |

- Demo account: **admin / achat2026**. Users are defined in `config-repo/api-gateway.yml`, the
  password stored as a BCrypt hash (`{bcrypt}$2a$10$...`).
- Stateless: credentials are checked on every request, no session or cookie (so CSRF does not apply).
- Unauthenticated writes get `401` without `WWW-Authenticate`, so browsers do not show their own
  popup: the frontend and the Test Lab show a login form on the first write and replay the request.
- Swagger UI: **Authorize** button. Postman: credentials set on the collection (`{{username}}` /
  `{{password}}`); folder *0. Gateway security* checks that writes without a login are refused.
- Operator passwords (operateur-service) are also stored as BCrypt hashes.

## Frontend

Angular 21 + Angular Material, served by nginx on http://localhost:4200. nginx forwards `/api/**`
to the API Gateway, so the browser talks to a single origin (no CORS).

Every list page has a search box and filters (`frontend/src/app/shared/components/filter-bar.ts`):

| Page | Search | Filters |
|---|---|---|
| Products | code, label | category, stock, price range |
| Stocks | label | quantity range, below minimum only |
| Suppliers | code, name | category |
| Invoices | id, amount | cancelled, creation date range, amount range |
| Payments | - | settled, date range, amount paid range (+ invoice id) |
| Operators, categories, business sectors | name / code / label | - |

Development server: `cd frontend && npm ci && npm start` (proxies `/api` to http://localhost:8080).

## Test Lab

**http://localhost:8080/lab/** (also opened by http://localhost:8080/): a web page served by the
gateway that runs every test scenario and shows the results, without any terminal command.

- **Live panels** (every 2 s): health of every instance registered in Eureka, state of every
  circuit breaker (CLOSED / HALF_OPEN / OPEN) and rate limiter permits.
- **Scenario cards**, each with a request log (HTTP status, time, replica that answered,
  fallback reason) and a PASS / FAIL verdict:

| Scenario | What it proves |
|---|---|
| Normal call | gateway → product-service → stock-service through OpenFeign |
| Load balancing | requests split between replicas (gateway and Feign), bar charts |
| Rate limiter | 20 simultaneous requests, extra ones get HTTP 429 |
| Retry | 3 attempts 500 ms apart (Resilience4j retry events) |
| Failure 1 - service unavailable | retries, circuit breaker opens, fallback, automatic close |
| Failure 2 - response time > 5 s | call cut at 5 s, fallback |
| Failure 3 - corrupted response | invalid data detected, fallback |
| Failure 4 - misconfigured URL | wrong address pushed into the configuration, fallback, healed after fix |
| Failure 5 - database down | MySQL container stopped: clean 503, then reconnection without restart |
| Self-healing | stock-service processes killed: Docker restarts them, calls succeed again |
| CQRS / Axon | commands, events in Axon Server, projection, queries, rejected commands |
| Business flow | invoice priced via product-service, payments checked against the invoice |

**Run all scenarios** runs them one after the other and shows a summary table.
The database and crash scenarios control containers through the Docker socket mounted in the
gateway (`lab.docker.enabled`, enabled in `docker-compose.yml` only, whitelisted containers).

Code: `api-gateway/src/main/resources/static/lab/` (page) and
`api-gateway/src/main/java/tn/fst/achat/gateway/lab/` (`LabController`, `DockerControl`).

## Resilience

Calls from product-service to stock-service go through `StockIntegrationService`
(`product-service/.../services/StockIntegrationService.java`), protected by Resilience4j.
Settings live in [`config-repo/product-service.yml`](config-repo/product-service.yml).

| Pattern | Setting | Effect |
|---|---|---|
| Retry | 3 attempts, 500 ms apart | Transient errors are retried (not timeouts, not 4xx) |
| Circuit breaker | 50 % failures over 10 calls, open 10 s, 3 test calls | Stops calling a failing service, recovers automatically |
| Time limit | Feign read timeout 5 s | Responses slower than 5 s are failures |
| Rate limiter | 5 requests / second on `GET /produits/{id}` | Extra requests get HTTP 429 |
| Fallback | `stockFallback(...)` | Product returned with `stockStatus: UNAVAILABLE` and the reason |
| Gateway fallback | `/fallback/{service}` | Clean 503 when a whole service is unreachable |

### Failure scenarios

Failures are simulated through the gateway (applied to every replica):

| # | Failure | Trigger | Result on `GET /api/produits/3` |
|---|---|---|---|
| 1 | Service unavailable | `POST /api/chaos/stock?mode=DOWN` | 3 retries, then circuit breaker OPEN, fallback |
| 2 | Response time > 5 s | `POST /api/chaos/stock?mode=SLOW&delayMs=6000` | Fallback after 5 s (`TIMEOUT`) |
| 3 | Corrupted response | `POST /api/chaos/stock?mode=CORRUPT` | Response validation fails, fallback (`INVALID_RESPONSE`) |
| 4 | Misconfigured URL | `POST /api/chaos/product/network?url=http://stock-servise`, or set `clients.stock-service.url-override` in config-repo then `POST /actuator/refresh` | Fallback (`NO_INSTANCE`) |
| 5 | Database down | `docker compose stop mysql` | HTTP 503 "database temporarily unavailable" within 3 s |

Reset: `DELETE /api/chaos/stock`, `DELETE /api/chaos/product/network`, `docker compose start mysql`.

### Self-healing

| Outage | Recovery (no manual action) |
|---|---|
| Database stopped then restarted | Hikari reconnects on the next request (`initialization-fail-timeout: -1`) |
| Service process crashes | Docker restarts it (`restart: unless-stopped`) and it re-registers in Eureka |
| Dependency back after failures | Circuit breaker goes OPEN, then HALF_OPEN, then CLOSED automatically |
| Config server not ready at startup | Clients retry (`spring.cloud.config.fail-fast` + retry) |

## CQRS with Axon (product-service)

```
 POST/PUT/DELETE /api/cqrs/products           GET /api/cqrs/products[/{id}]
            |                                              |
       CommandGateway                                 QueryGateway
            v                                              v
  ProductAggregate (@CommandHandler:              ProductProjection (@QueryHandler)
  business rules) --apply()--> events                      ^
            |                                              | reads
            v                                              |
     Axon Server (event store) --events--> ProductProjection (@EventHandler) --> MySQL product_view
```

| Part | Class | Package `tn.fst.achat.product.cqrs` |
|---|---|---|
| Commands | `CreateProductCommand`, `UpdateProductCommand`, `UpdateProductStockCommand`, `DeleteProductCommand` | `commands` |
| Events | `ProductCreatedEvent`, `ProductUpdatedEvent`, `ProductStockUpdatedEvent`, `ProductDeletedEvent` | `events` |
| Aggregate | `ProductAggregate` (event sourced: state rebuilt from its events) | `aggregate` |
| Projection | `ProductProjection` (`@EventHandler` + `@QueryHandler`), read model `ProductView` | `projection`, `queries` |
| REST | `ProductCommandController` (write), `ProductQueryController` (read) | `api` |

Business rules (checked by the aggregate): price > 0, stock can never go negative, a product
with stock left cannot be deleted. `GET /api/cqrs/products/{id}/events` returns the full event
history from Axon Server. When product-service is scaled to several instances, Axon Server routes
commands and queries to any of them, and the projection position is stored in MySQL
(`token_entry`), so each event is projected exactly once.

```bash
scripts/cqrs-test.sh     # 10 checks, end to end through the gateway
```

Axon Server dashboard: http://localhost:8024

## Monitoring

| Tool | What it shows | Where it is configured |
|---|---|---|
| Micrometer | Metrics of every service (`/actuator/prometheus`), custom counters `achat.stock.fallbacks` and `achat.remote.fallbacks` | `micrometer-registry-prometheus` in each `pom.xml`, `management.*` in `config-repo/application.yml` |
| Prometheus | Scrapes every instance found in Eureka (new replicas are picked up automatically) | `monitoring/prometheus/prometheus.yml` (`eureka_sd_configs`) |
| Grafana | 3 provisioned dashboards + 5 alert rules (loaded at startup) | `monitoring/grafana/` |
| Zipkin | One trace per request across gateway and services (Feign calls included) | `micrometer-tracing-bridge-brave`, `management.tracing.*` |

Grafana dashboards (http://localhost:3000, admin / admin):

- **Achat - Microservices overview**: instances up, traffic, p95 latency, HTTP status, requests per replica (load balancing), database connections, JVM
- **Achat - Resilience (Resilience4j)**: circuit breaker state timeline (CLOSED / HALF_OPEN / OPEN), failure rate, retries, rate limiter, fallbacks by reason
- **JVM (Micrometer)**: community dashboard 4701

Grafana alert rules (Alerting > Alert rules, folder *Achat Microservices*), provisioned from
`monitoring/grafana/provisioning/alerting/alert-rules.yml`:

| Alert | Fires when | Severity |
|---|---|---|
| Service down (no healthy instance) | a service seen in the last 2 minutes has no instance up | critical |
| Circuit breaker open | a Resilience4j circuit breaker is OPEN | warning |
| High 5xx error rate | a service returns more than 0.2 server errors per second for 30 s | warning |
| Fallbacks in use | a service answered with a fallback during the last minute | info |
| Rate limiter rejecting requests | requests are rejected with HTTP 429 | info |

## Load balancing

stock-service runs 2 replicas. Spring Cloud LoadBalancer (round robin) spreads the traffic in two
places: in the gateway (`lb://` routes) and in the OpenFeign client of product-service.

```bash
scripts/load-balancing-test.sh 20
```

```
2) Gateway -> stock-service (20 x GET /api/stocks/1)
    stock-service:59fa6e674d81:8083                 10 requests
    stock-service:e8cec354d60a:8083                 10 requests
3) product-service -> stock-service through OpenFeign (20 x GET /api/produits/3)
    stock-service:59fa6e674d81:8083                 10 calls
    stock-service:e8cec354d60a:8083                 10 calls
```

Any service can be scaled the same way, e.g. `docker compose up -d --scale product-service=2`
(new instances register in Eureka and are scraped by Prometheus automatically).

### Memory

Every JVM is capped (`-Xmx256m`, see `JAVA_TOOL_OPTIONS` in `docker-compose.yml`) so the whole
stack runs in about 4 GB of Docker memory.

## Code quality

### Unit tests

42 unit tests (JUnit 5, Mockito, AssertJ, Axon test fixture), no Spring context or database needed:

| Service | What is tested |
|---|---|
| product-service | `ProductAggregate` business rules (given / when / then), stock response validation, fallback and failure reasons, retry decisions, stock assignment when stock-service is down |
| facture-service | invoice lines priced with product-service prices and discounts, supplier check, totals rounding |
| reglement-service | remaining amount, settlement, over-payment and cancelled invoice refused, recovery rate |
| stock / fournisseur / operateur | search, updates, not-found cases, sector assignment, BCrypt passwords, invoice reassignment |

```bash
./mvnw test          # coverage report per service: <service>/target/site/jacoco/index.html
```

### SonarQube

SonarQube runs only when asked (it needs about 2 GB of memory):

```bash
docker compose stop                                   # optional: free memory first
docker compose --profile quality up -d sonarqube      # http://localhost:9000 (admin / admin on first login)
# create a token in SonarQube (My Account > Security), then:
./mvnw verify org.sonarsource.scanner.maven:sonar-maven-plugin:sonar -Dsonar.token=<token>
```

Latest analysis: **quality gate passed**, 0 bugs, 0 vulnerabilities, 0 security hotspots,
0 code smells, 3.4 % duplication, 31 % coverage (configuration classes, DTOs and entities are
excluded from coverage, see `sonar.coverage.exclusions` in `pom.xml`).

## Assignment checklist

| Requirement | Where |
|---|---|
| Config Server (centralised configuration) | `config-server/`, files in `config-repo/` |
| Eureka Server (discovery) | `eureka-server/`, every service registers (http://localhost:8761) |
| Business microservices, one database each | 6 services, 6 MySQL databases (`mysql/init.sql`), Flyway migrations |
| API Gateway (routing and security) | `api-gateway/`, routes in `config-repo/api-gateway.yml`, login for write requests (see [Security](#security)) |
| Sync communication REST + OpenFeign | `@FeignClient` in product, facture, reglement, operateur services |
| Swagger | http://localhost:8080/swagger-ui.html (all services) |
| Postman | `postman/achat-microservices.postman_collection.json` (47 requests, self-checking) |
| Zipkin + Micrometer | tracing in every service, metrics on `/actuator/prometheus` |
| Resilience4j in `product-service.yml`: retry 3 × 500 ms, rate limiter 5 / s, circuit breaker | `config-repo/product-service.yml` |
| Fallback method | `StockIntegrationService#stockFallback`, gateway `FallbackController` |
| Prometheus + Grafana | `monitoring/`, 3 dashboards, 5 alert rules |
| 5 failure types (unavailable, > 5 s, wrong data, wrong URL, database down) | see [Failure scenarios](#failure-scenarios), Test Lab |
| Load balancing between instances, tested | Spring Cloud LoadBalancer, `scripts/load-balancing-test.sh`, Test Lab |
| CQRS + Axon + MySQL, Axon Server in Docker | `product-service/src/main/java/tn/fst/achat/product/cqrs/`, `axonserver` in `docker-compose.yml` |
| Commands, events, models / aggregate / projector with `@QueryHandler` / REST | `cqrs/commands`, `cqrs/events`, `cqrs/aggregate`, `cqrs/projection`, `cqrs/api` |
| Tests and validation | 42 unit tests, Test Lab (12 scenarios), CQRS and load balancing scripts, Postman |

## Where is it in the code

| Question | File |
|---|---|
| REST API | `*-service/src/main/java/.../controllers/*Controller.java` (e.g. `product-service/src/main/java/tn/fst/achat/product/controllers/ProduitRestController.java`) |
| OpenFeign client | `product-service/src/main/java/tn/fst/achat/product/clients/StockClient.java` (also `facture-service/.../clients/ProduitClient.java`, `FournisseurClient.java`) |
| Load balancer | `lb://` routes in `config-repo/api-gateway.yml` + OpenFeign (Spring Cloud LoadBalancer, from the Eureka client starter) |
| Resilience4j annotations | `product-service/src/main/java/tn/fst/achat/product/services/StockIntegrationService.java` (`@Retry`, `@CircuitBreaker`), `ProduitRestController#retrieveProduit` (`@RateLimiter`) |
| Resilience4j settings | `config-repo/product-service.yml` |
| Fallback | `StockIntegrationService#stockFallback`, `FailureReason` (why it failed), gateway `FallbackController` |
| Which errors are retried | `product-service/src/main/java/tn/fst/achat/product/resilience/RetryOnTransientFailure.java` |
| Corrupted response detection | `StockIntegrationService#validate` |
| Misconfigured URL | `product-service/src/main/java/tn/fst/achat/product/config/StockClientProperties.java`, `clients/StockUrlOverrideInterceptor.java` |
| Database down handling | `*ExceptionHandler.java` (`handleDatabaseDown`), Hikari settings in `config-repo/*-service.yml` |
| Micrometer | `micrometer-registry-prometheus` in every `pom.xml`, `management.*` in `config-repo/application.yml`, custom counter in `StockIntegrationService#stockFallback` |
| Tracing (Zipkin) | `micrometer-tracing-bridge-brave`, `zipkin-reporter-brave`, `feign-micrometer` + `management.tracing` |
| Aggregate | `product-service/src/main/java/tn/fst/achat/product/cqrs/aggregate/ProductAggregate.java` |
| Projection + `@QueryHandler` | `product-service/src/main/java/tn/fst/achat/product/cqrs/projection/ProductProjection.java` |
| Commands / events | `product-service/src/main/java/tn/fst/achat/product/cqrs/commands/`, `product-service/src/main/java/tn/fst/achat/product/cqrs/events/` |
| Config Server / Eureka / Gateway | `config-server/`, `eureka-server/`, `api-gateway/` |
| Gateway security | `api-gateway/.../security/SecurityConfig.java`, users in `config-repo/api-gateway.yml` |

## Project structure

```
config-repo/        centralised configuration (one file per service + shared application.yml)
config-server/      Spring Cloud Config Server
eureka-server/      Netflix Eureka registry
api-gateway/        Spring Cloud Gateway (routes, CORS, fallback, Swagger aggregation)
product-service/    products + categories, Feign client to stock-service
stock-service/      stock inventory + chaos endpoints (failure simulation)
fournisseur-service/ suppliers, supplier details, business sectors
facture-service/    invoices; prices lines via product-service, checks suppliers
reglement-service/  payments, revenue, recovery rate; checks invoices
operateur-service/  operators (BCrypt passwords) and their invoices
frontend/           Angular app served by nginx, /api proxied to the gateway
monitoring/         Prometheus scrape config, Grafana provisioning + dashboards
scripts/            test scripts (load balancing, CQRS)
postman/            Postman collection (run it with the Collection Runner or newman)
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
First start takes about 3 minutes; then open the Test Lab (http://localhost:8080/lab/) and click
**Run all scenarios**, or run the Postman collection:

```bash
npx newman run postman/achat-microservices.postman_collection.json
```
