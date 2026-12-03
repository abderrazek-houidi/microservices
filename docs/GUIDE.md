# Operating guide

How to run, stop and test the Achat microservices project, and what every folder contains.
All commands are run from the project root (the folder that contains `docker-compose.yml`).
On Windows, use **Git Bash** for the `./mvnw` and `scripts/*.sh` commands.

- [1. Prerequisites](#1-prerequisites)
- [2. First start](#2-first-start)
- [3. URLs and accounts](#3-urls-and-accounts)
- [4. Day-to-day operations](#4-day-to-day-operations)
- [5. Testing](#5-testing)
- [6. Folder map](#6-folder-map)
- [7. Troubleshooting](#7-troubleshooting)

---

## 1. Prerequisites

| Tool | Version | Used for |
|---|---|---|
| Docker Desktop | recent, with **at least 5 GB of memory** (Settings > Resources) | running the whole stack |
| JDK | **21 or newer** | building the jars (`./mvnw`) |
| Node.js | 20+ (optional) | Postman tests with `npx newman`, frontend dev server |
| Git Bash (Windows) | | running the `.sh` scripts |

Ports used on your machine: **8080** (gateway), **4200** (frontend), **8761** (Eureka), **8888** (config server),
**3000** (Grafana), **9090** (Prometheus), **9411** (Zipkin), **8024 / 8124** (Axon Server), **3307** (MySQL),
**9000** (SonarQube, only when started). The business services have no host port: they are reached through the gateway.

---

## 2. First start

```bash
cp .env.example .env                 # first time only (database and Grafana passwords)
./mvnw clean package -DskipTests     # builds the 9 Java services (~40 s)
docker compose up -d --build         # builds the images and starts 16 containers
```

The first start takes **2 to 3 minutes**. Containers start in order thanks to health checks:
MySQL and Eureka, then the config server, then the gateway and the business services.

Check that everything is up:

```bash
docker compose ps        # every Spring service must show "(healthy)"
```

`axonserver`, `grafana` and `prometheus` have no health check: "Up" is enough for them.
When everything is healthy, open the Test Lab: http://localhost:8080/lab/

---

## 3. URLs and accounts

| What | URL | Account |
|---|---|---|
| **Test Lab** (all test scenarios) | http://localhost:8080/lab/ | admin / achat2026 (asked on the first action) |
| **Frontend** (Angular) | http://localhost:4200 | admin / achat2026 (asked on the first change) |
| API Gateway | http://localhost:8080/api/... | reads public, writes need admin / achat2026 |
| Swagger (all services) | http://localhost:8080/swagger-ui.html | "Authorize" button for write requests |
| Eureka | http://localhost:8761 | - |
| Config server | http://localhost:8888/product-service/default | - |
| Grafana | http://localhost:3000 | admin / admin (you can skip the password change) |
| Prometheus | http://localhost:9090/targets | - |
| Zipkin | http://localhost:9411 | - |
| Axon Server | http://localhost:8024 | - |
| MySQL | `localhost:3307` | root / root, or achat_user / achat_pass |
| SonarQube (optional) | http://localhost:9000 | admin / admin on a fresh install |

---

## 4. Day-to-day operations

### Stop and start

| Goal | Command |
|---|---|
| Stop everything, **keep** containers and data | `docker compose stop` |
| Start again after `stop` | `docker compose start` |
| Remove the containers, **keep** the data (volumes) | `docker compose down` |
| Start again after `down` | `docker compose up -d` |
| **Reset everything** (deletes all data: databases, Axon events, Grafana) | `docker compose down -v` |
| Stop / start a single service | `docker compose stop stock-service` / `docker compose start stock-service` |
| Restart a single service | `docker compose restart product-service` |

After `down -v`, the next `up -d` recreates the databases with their sample data (Flyway migrations).

### See what is happening

```bash
docker compose ps                              # status of every container
docker compose logs -f product-service         # follow the logs of one service (Ctrl+C to quit)
docker compose logs --since 5m api-gateway     # last 5 minutes
docker stats --no-stream                       # memory / CPU per container (~4.5 GB in total)
```

### After changing code

```bash
./mvnw -q package -DskipTests -pl product-service      # rebuild one service
docker compose up -d --build product-service           # rebuild its image and replace the container
```

Frontend: `docker compose up -d --build frontend`. Build images while the rest of the stack is stopped
if Docker is short on memory (`docker compose stop`, then `docker compose build`, then `docker compose up -d`).

### After changing configuration (`config-repo/`)

The config server reads `config-repo/` directly (mounted folder), so edits are visible immediately.
Then either restart the service (`docker compose restart product-service`) or refresh it without a restart:

```bash
docker compose exec product-service curl -s -X POST localhost:8081/actuator/refresh
```

### Scale a service

```bash
docker compose up -d --scale product-service=2    # new instances register in Eureka and are load balanced
```

stock-service runs **2 replicas** by default (load balancing demo). Each extra Java service uses ~300 MB.

---

## 5. Testing

All write requests need the gateway account **admin / achat2026**. The tools below send it for you.

### 5.1 Test Lab (web page, no terminal)

1. Open http://localhost:8080/lab/
2. Click **Run all scenarios** (log in with admin / achat2026 when asked).
3. After ~3 minutes the summary table shows **12 / 12 passed**.

Each card can also be run alone with its **Run** button. The two panels at the top refresh every 2 s:
health of every instance, and the state of every circuit breaker (CLOSED / HALF_OPEN / OPEN).

| Card | What it does |
|---|---|
| Normal call | gateway → product-service → stock-service (OpenFeign) |
| Load balancing | 20 requests, bar charts per replica (gateway and Feign) |
| Rate limiter | 20 requests at once: 5 accepted, the rest HTTP 429 |
| Retry | stock-service fails: 3 attempts 500 ms apart, then fallback |
| Failure 1 | service unavailable: retries, circuit breaker opens, closes again by itself |
| Failure 2 | stock-service answers after 6 s: cut at 5 s, fallback |
| Failure 3 | corrupted data: rejected by validation, fallback |
| Failure 4 | wrong stock-service URL pushed into the configuration, fallback, healed after the fix |
| CQRS / Axon | commands, events, projection, queries, rejected commands, event history |
| Business flow | invoice priced via product-service, payments checked via facture-service |
| Failure 5 | **stops the MySQL container**: clean 503, then reconnection without restart |
| Self-healing | **kills the stock-service processes**: Docker restarts them, calls succeed again |

The last two control real containers (through the Docker socket mounted in the gateway).

### 5.2 Unit tests

```bash
./mvnw test
```

42 tests (JUnit 5, Mockito, Axon test fixture), no database or Docker needed.
Coverage report of each service: `<service>/target/site/jacoco/index.html`.

### 5.3 Postman

**In Postman:** File > Import > `postman/achat-microservices.postman_collection.json`, then
**Run collection** (Collection Runner). The credentials are already set on the collection
(variables `username` / `password`).

**From the terminal:**

```bash
npx newman run postman/achat-microservices.postman_collection.json
```

Expected: 47 requests, 63 assertions, 0 failed. The folders cover security (401 without login),
every service, invoices and payments, CQRS and failures 1 to 4.

### 5.4 Test scripts

```bash
bash scripts/load-balancing-test.sh 20    # stock-service: about 10 / 10 split (gateway and Feign)
bash scripts/cqrs-test.sh                 # 10 checks on the CQRS flow
```

`cqrs-test.sh` reads the account from `ACHAT_USER` / `ACHAT_PASSWORD` (default admin / achat2026).

### 5.5 Failure scenarios by hand (curl)

```bash
A=admin:achat2026
curl -s -u $A -X POST "localhost:8080/api/chaos/stock?mode=DOWN"                 # 1: unavailable
curl -s -u $A -X POST "localhost:8080/api/chaos/stock?mode=SLOW&delayMs=6000"    # 2: slow (> 5 s)
curl -s -u $A -X POST "localhost:8080/api/chaos/stock?mode=CORRUPT"              # 3: corrupted data
curl -s -u $A -X POST "localhost:8080/api/chaos/product/network?url=http://stock-servise"   # 4: wrong URL

curl -s localhost:8080/api/produits/3        # look at "stockStatus" and "stockMessage"

curl -s -u $A -X DELETE localhost:8080/api/chaos/stock              # back to normal (1 to 3)
curl -s -u $A -X DELETE localhost:8080/api/chaos/product/network    # back to normal (4)
curl -s -u $A -X POST localhost:8080/lab-api/circuitbreakers/reset  # close every circuit breaker
```

```bash
docker compose stop mysql     # 5: database down -> services answer 503
docker compose start mysql    #    they reconnect by themselves within ~10 s

docker compose exec --index 1 stock-service sh -c "kill 1"   # crash: Docker restarts the container
```

Use `kill 1` to simulate a crash: `docker compose stop` is a manual stop, and Docker does not
restart manually stopped containers.

### 5.6 Monitoring

| Where | What to look at |
|---|---|
| Grafana > Dashboards > *Achat Microservices* | **Overview** (traffic, latency, load balancing, JVM), **Resilience** (circuit breaker timeline, retries, rate limiter, fallbacks), **JVM** |
| Grafana > Alerting > Alert rules | 5 rules: service down, circuit breaker open, 5xx errors, fallbacks, rate limiting |
| Zipkin > Run query | one trace per request across gateway, product-service and stock-service |
| Prometheus > Status > Targets | every instance, discovered through Eureka |
| Axon Server > Overview / Events | product-service connected, CQRS events stored |

Run a few Test Lab scenarios first so the dashboards have data.

### 5.7 SonarQube (optional, needs ~2 GB)

```bash
docker compose stop                                  # free memory
docker compose --profile quality up -d sonarqube     # wait ~1 min, then http://localhost:9000
```

1. Log in with admin / admin and set a new password.
2. My Account > Security > generate a **Global Analysis Token**.
3. Run the analysis (tests + coverage + upload):

```bash
./mvnw verify org.sonarsource.scanner.maven:sonar-maven-plugin:sonar -Dsonar.token=<token>
```

4. Open http://localhost:9000/dashboard?id=achat-microservices
5. When done: `docker compose --profile quality stop sonarqube` and `docker compose start`.

### 5.8 Frontend development server (optional)

```bash
cd frontend
npm ci
npm start -- --port 4300     # 4200 is used by the frontend container
```

The dev server proxies `/api` to the gateway on http://localhost:8080 (`proxy.conf.js`).

---

## 6. Folder map

### Project root

| Item | Contents |
|---|---|
| `pom.xml` | Parent Maven project: lists the 9 Java modules, Spring Boot / Spring Cloud / Axon versions, JaCoCo and Sonar settings |
| `mvnw`, `mvnw.cmd`, `.mvn/` | Maven wrapper (no Maven installation needed) |
| `docker-compose.yml` | The whole stack: infrastructure, Spring services, frontend, SonarQube (profile `quality`), memory limits |
| `.env.example` | Passwords used by docker compose (copy to `.env`) |
| `README.md` | Project overview, assignment checklist, where each feature is in the code |
| `config-repo/` | Centralised configuration served by the config server |
| `config-server/`, `eureka-server/`, `api-gateway/` | Spring Cloud infrastructure services |
| `product-service/` ... `operateur-service/` | The 6 business microservices |
| `frontend/` | Angular application |
| `monitoring/` | Prometheus and Grafana configuration |
| `mysql/` | Database initialisation |
| `postman/` | Postman collection |
| `scripts/` | Test scripts |
| `docs/` | This guide and screenshots |

### `config-repo/` (configuration)

| File | Contents |
|---|---|
| `application.yml` | Shared by every service: Eureka client, actuator endpoints, metrics, tracing (Zipkin), Flyway retry, no load balancer retry |
| `api-gateway.yml` | Routes `/api/**` to each service, CORS, gateway circuit breakers, Swagger aggregation, Test Lab settings, **gateway users** |
| `product-service.yml` | Database, Feign timeouts, **Resilience4j** (retry, circuit breaker, rate limiter), Axon Server address, stock-service URL override |
| `stock-service.yml`, `fournisseur-service.yml` | Database settings |
| `facture-service.yml`, `reglement-service.yml`, `operateur-service.yml` | Database, Feign timeouts, Resilience4j defaults |

### Infrastructure services

| Folder | Contents |
|---|---|
| `config-server/` | Spring Cloud Config Server (`@EnableConfigServer`), reads `config-repo/` |
| `eureka-server/` | Netflix Eureka registry (`@EnableEurekaServer`) |
| `api-gateway/` | Spring Cloud Gateway |
| `api-gateway/.../gateway/FallbackController.java` | Answer (503) when a whole service is unreachable |
| `api-gateway/.../gateway/security/` | Login for write requests (`SecurityConfig`), users from the configuration |
| `api-gateway/.../gateway/lab/` | Backend of the Test Lab: instance health, circuit breakers, Prometheus proxy, Docker control |
| `api-gateway/src/main/resources/static/lab/` | The Test Lab page (`index.html`, `lab.js`, `lab.css`) |

### Business services

Every service has the same layout (`<service>/src/main/java/tn/fst/achat/<name>/`):

| Package / folder | Contents |
|---|---|
| `controllers/` | REST controllers and exception handlers (404, 409, 503 "database unavailable"...) |
| `services/` | Business logic; `RemoteServices` / `StockIntegrationService` = calls to other services with Retry + CircuitBreaker + fallback |
| `clients/` | OpenFeign clients (`@FeignClient`) and the DTOs they receive |
| `repositories/` | Spring Data JPA repositories (search and filter queries) |
| `entities/` | JPA entities |
| `dto/` | Request / response objects of the REST API |
| `exceptions/` | Business exceptions |
| `config/` | Swagger (`OpenApiConfig`), `X-Instance` header filter, other settings |
| `resilience/` | Which errors are retried, failure reasons (product, facture, reglement, operateur) |
| `src/main/resources/application.yml` | Only the service name, port and config server address (the rest is in `config-repo/`) |
| `src/main/resources/db/migration/` | Flyway SQL migrations: tables and sample data |
| `src/test/java/` | Unit tests |
| `Dockerfile` | Image built from the jar in `target/` |

Specific folders:

| Folder | Contents |
|---|---|
| `product-service/.../cqrs/` | CQRS with Axon: `commands/`, `events/`, `aggregate/` (`ProductAggregate`), `projection/` (`ProductProjection`, `@QueryHandler`), `queries/` (read model), `api/` (command and query REST controllers) |
| `product-service/.../chaos/` | Failure 4: pushes a wrong stock-service URL into the configuration |
| `stock-service/.../chaos/` | Failures 1 to 3: makes stock-service down, slow or return corrupted data |

| Service | Owns | Calls |
|---|---|---|
| product-service | products, categories, CQRS products | stock-service |
| stock-service | stocks | - |
| fournisseur-service | suppliers, details, business sectors | - |
| facture-service | invoices and invoice lines | product-service, fournisseur-service |
| reglement-service | payments, revenue, recovery rate | facture-service |
| operateur-service | operators and their invoices | facture-service |

### Frontend (`frontend/`)

| Folder / file | Contents |
|---|---|
| `src/app/features/` | One folder per page group: products, categories, stocks, suppliers, sectors, invoices, payments, operators (list, detail, form) |
| `src/app/core/api/` | Generic REST client, error handling |
| `src/app/core/auth/` | Login: credentials, login dialog, interceptor that adds the `Authorization` header |
| `src/app/core/services/`, `core/models/` | One API service and model per resource |
| `src/app/core/layout/` | Application shell (menu, toolbar, log in / log out) |
| `src/app/shared/components/` | Reusable components, including `filter-bar.ts` (search box and filters of every list) |
| `nginx.conf.template` | nginx serves the app and forwards `/api` to the gateway |
| `proxy.conf.js` | Same forwarding for the dev server |
| `Dockerfile` | Builds the app (Node) and serves it with nginx |

### Monitoring, database, tests

| Folder / file | Contents |
|---|---|
| `monitoring/prometheus/prometheus.yml` | Scrape configuration: every instance found in Eureka |
| `monitoring/grafana/provisioning/datasources/` | Prometheus and Zipkin data sources |
| `monitoring/grafana/provisioning/dashboards/` + `monitoring/grafana/dashboards/` | Dashboard loading + the 3 dashboards (JSON) |
| `monitoring/grafana/provisioning/alerting/alert-rules.yml` | The 5 alert rules |
| `mysql/init.sql` | Creates the 6 databases and grants the application user |
| `postman/achat-microservices.postman_collection.json` | Postman collection (47 requests with checks) |
| `scripts/load-balancing-test.sh` | Load balancing test |
| `scripts/cqrs-test.sh` | CQRS end-to-end test |
| `docs/` | This guide, screenshots |

---

## 7. Troubleshooting

| Problem | Fix |
|---|---|
| A service stays `(health: starting)` / `unhealthy` | `docker compose logs <service>`; it often waits for MySQL or the config server and recovers alone. Otherwise `docker compose restart <service>` |
| `503 ... is currently unavailable` right after startup | The gateway has not seen the new instance yet, or its circuit breaker opened during startup: wait 30 s |
| `401` on a POST / PUT / DELETE | Log in (admin / achat2026), or add `-u admin:achat2026` to curl |
| `429 Too Many Requests` | Rate limiter (5 requests per second on `GET /api/produits/{id}`): expected, wait 1 s |
| Docker answers `500 Internal Server Error` / engine stopped | Docker Desktop ran out of memory: restart Docker Desktop, give it more memory, build images with the stack stopped |
| `port is already allocated` | Another program uses the port (often a local MySQL on 3306: this project uses 3307) |
| Products show `stockStatus: UNAVAILABLE` | A failure scenario is still active: `DELETE /api/chaos/stock` and `DELETE /api/chaos/product/network` (see 5.5) |
| Start from a clean state | `docker compose down -v` then `docker compose up -d` |
| `bash: ./mvnw: Permission denied` | `chmod +x mvnw` |
