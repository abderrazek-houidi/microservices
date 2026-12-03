package tn.fst.achat.gateway.lab;

import java.net.URI;
import java.time.Duration;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.ReactiveDiscoveryClient;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Backend of the Test Lab page (/lab/). Aggregates information the page cannot
 * get directly from the browser: health of every instance registered in Eureka,
 * circuit breaker / rate limiter states, retry events, Prometheus queries and
 * container control for the outage scenarios.
 */
@RestController
@RequestMapping("/lab-api")
public class LabController {

    private static final Duration TIMEOUT = Duration.ofSeconds(2);
    private static final Set<String> RESILIENT_SERVICES = Set.of(
            "product-service", "facture-service", "reglement-service", "operateur-service");

    private final ReactiveDiscoveryClient discovery;
    private final DockerControl docker;
    private final WebClient http = WebClient.create();
    private final String prometheusUrl;

    public LabController(ReactiveDiscoveryClient discovery, DockerControl docker,
                         @Value("${lab.prometheus-url:http://localhost:9090}") String prometheusUrl) {
        this.discovery = discovery;
        this.docker = docker;
        this.prometheusUrl = prometheusUrl;
    }

    /** Every instance registered in Eureka, with its /actuator/health status. */
    @GetMapping("/instances")
    public Mono<List<Map<String, Object>>> instances() {
        return discovery.getServices()
                .flatMap(discovery::getInstances)
                .flatMap(this::health)
                .collectSortedList(Comparator.comparing((Map<String, Object> m) -> (String) m.get("service"))
                        .thenComparing(m -> (String) m.get("instance")));
    }

    /** Circuit breakers and rate limiters of every instance of the services that use Resilience4j. */
    @GetMapping("/resilience")
    public Mono<List<Map<String, Object>>> resilience() {
        return Flux.fromIterable(RESILIENT_SERVICES)
                .flatMap(discovery::getInstances)
                .flatMap(instance -> Mono.zip(
                                actuator(instance, "circuitbreakers"),
                                actuator(instance, "health").defaultIfEmpty(Map.of()))
                        .map(t -> {
                            Map<String, Object> m = new LinkedHashMap<>();
                            m.put("service", instance.getServiceId().toLowerCase());
                            m.put("instance", instance.getInstanceId());
                            m.put("circuitBreakers", t.getT1().getOrDefault("circuitBreakers", Map.of()));
                            m.put("rateLimiters", rateLimiters(t.getT2()));
                            return m;
                        }))
                .collectSortedList(Comparator.comparing((Map<String, Object> m) -> (String) m.get("instance")));
    }

    /** Puts every circuit breaker back to CLOSED with empty statistics (clean start for a test). */
    @PostMapping("/circuitbreakers/reset")
    @SuppressWarnings("unchecked")
    public Mono<List<String>> resetBreakers() {
        return Flux.fromIterable(RESILIENT_SERVICES)
                .flatMap(discovery::getInstances)
                .flatMap(instance -> actuator(instance, "circuitbreakers")
                        .flatMapMany(body -> Flux.fromIterable(
                                ((Map<String, Object>) body.getOrDefault("circuitBreakers", Map.of())).keySet()))
                        .flatMap(name -> http.post()
                                .uri(instance.getUri() + "/actuator/circuitbreakers/" + name)
                                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                                .bodyValue(Map.of("updateState", "CLOSE"))
                                .retrieve().toBodilessEntity()
                                .map(r -> instance.getInstanceId() + " " + name + " CLOSED")
                                .timeout(TIMEOUT)
                                .onErrorResume(e -> Mono.just(instance.getInstanceId() + " " + name + " FAILED"))))
                .collectList();
    }

    /** Latest Resilience4j retry events of a service (all instances). */
    @GetMapping("/retry-events")
    @SuppressWarnings("unchecked")
    public Mono<List<Map<String, Object>>> retryEvents(@RequestParam(defaultValue = "product-service") String service,
                                                       @RequestParam(defaultValue = "12") int limit) {
        return discovery.getInstances(service)
                .flatMap(instance -> actuator(instance, "retryevents")
                        .flatMapMany(body -> Flux.fromIterable(
                                (List<Map<String, Object>>) body.getOrDefault("retryEvents", List.of())))
                        .map(e -> {
                            Map<String, Object> m = new LinkedHashMap<>(e);
                            m.put("instance", instance.getInstanceId());
                            return m;
                        }))
                .collectSortedList(Comparator.comparing((Map<String, Object> m) -> String.valueOf(m.get("creationTime"))))
                .map(list -> list.subList(Math.max(0, list.size() - limit), list.size()));
    }

    /** Proxy to the Prometheus HTTP API (instant query). */
    @GetMapping("/prometheus")
    public Mono<Map> prometheus(@RequestParam String query) {
        URI uri = URI.create(prometheusUrl + "/api/v1/query?query="
                + java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8));
        return http.get().uri(uri).retrieve().bodyToMono(Map.class).timeout(Duration.ofSeconds(5));
    }

    @GetMapping("/docker")
    public Map<String, Object> dockerInfo() {
        return Map.of("enabled", docker.isEnabled(), "services", DockerControl.ALLOWED);
    }

    @GetMapping("/docker/{service}")
    public Mono<List<Map<String, Object>>> containers(@PathVariable String service) {
        return docker.containers(service);
    }

    @PostMapping("/docker/{service}/{action}")
    public Mono<List<Map<String, Object>>> dockerAction(@PathVariable String service, @PathVariable String action) {
        return docker.act(service, action);
    }

    @ExceptionHandler({IllegalArgumentException.class, IllegalStateException.class})
    public ResponseEntity<Map<String, String>> badRequest(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
    }

    // ------------------------------------------------------------------ helpers

    private Mono<Map<String, Object>> health(ServiceInstance instance) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("service", instance.getServiceId().toLowerCase());
        m.put("instance", instance.getInstanceId());
        m.put("uri", instance.getUri().toString());
        long start = System.nanoTime();
        return actuator(instance, "health")
                .map(body -> {
                    m.put("status", body.getOrDefault("status", "UNKNOWN"));
                    m.put("db", dbStatus(body));
                    m.put("ms", (System.nanoTime() - start) / 1_000_000);
                    return m;
                })
                .switchIfEmpty(Mono.fromSupplier(() -> {
                    m.put("status", "UNREACHABLE");
                    m.put("db", null);
                    return m;
                }));
    }

    /** Rate limiter permits come from the health endpoint (components.rateLimiters.details). */
    private static Map<String, Object> rateLimiters(Map<String, Object> health) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (health.get("components") instanceof Map<?, ?> c && c.get("rateLimiters") instanceof Map<?, ?> rl
                && rl.get("details") instanceof Map<?, ?> details) {
            details.forEach((name, v) -> {
                if (v instanceof Map<?, ?> d && d.get("details") instanceof Map<?, ?> inner) {
                    out.put(String.valueOf(name), inner);
                }
            });
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static String dbStatus(Map<String, Object> health) {
        Object components = health.get("components");
        if (components instanceof Map<?, ?> c && c.get("db") instanceof Map<?, ?> db) {
            return String.valueOf(((Map<String, Object>) db).get("status"));
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private Mono<Map<String, Object>> actuator(ServiceInstance instance, String endpoint) {
        return http.get().uri(instance.getUri() + "/actuator/" + endpoint)
                .exchangeToMono(r -> r.bodyToMono(Map.class).map(b -> (Map<String, Object>) b))
                .timeout(TIMEOUT)
                .onErrorResume(e -> Mono.empty());
    }

    /** Opens the Test Lab from the gateway root. */
    @RestController
    static class LabRedirect {

        @GetMapping({"/", "/lab", "/lab/"})
        public Mono<Void> lab(ServerHttpResponse response) {
            response.setStatusCode(HttpStatus.FOUND);
            response.getHeaders().setLocation(URI.create("/lab/index.html"));
            return response.setComplete();
        }
    }
}
