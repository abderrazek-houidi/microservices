package tn.fst.achat.gateway.lab;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.netty.channel.unix.DomainSocketAddress;
import io.netty.handler.codec.http.HttpMethod;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.netty.ByteBufFlux;
import reactor.netty.http.client.HttpClient;

/**
 * Minimal Docker Engine API client (over /var/run/docker.sock) used by the Test Lab
 * to stop / start / crash containers for the outage and self-healing scenarios.
 * <p>Only enabled when {@code lab.docker.enabled=true} (docker-compose, local demo)
 * and only for the whitelisted compose services below.
 */
@Component
public class DockerControl {

    private static final Logger log = LoggerFactory.getLogger(DockerControl.class);

    static final Set<String> ALLOWED = Set.of("mysql", "stock-service", "fournisseur-service",
            "facture-service", "reglement-service", "operateur-service");

    private final boolean enabled;
    private final HttpClient docker;
    private final ObjectMapper json;

    public DockerControl(@Value("${lab.docker.enabled:false}") boolean enabled,
                         @Value("${lab.docker.socket:/var/run/docker.sock}") String socket,
                         ObjectMapper json) {
        this.enabled = enabled;
        this.json = json;
        // Relative URIs + remoteAddress = requests go through the Unix socket.
        this.docker = HttpClient.create()
                .remoteAddress(() -> new DomainSocketAddress(socket))
                .headers(h -> h.set("Host", "docker"))
                .responseTimeout(Duration.ofSeconds(30));
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Containers of a compose service, with state and restart count. */
    public Mono<List<Map<String, Object>>> containers(String service) {
        return check(service).thenMany(listIds(service))
                .flatMap(id -> call(HttpMethod.GET, "/containers/" + id + "/json", null))
                .map(body -> describe(parse(body)))
                .collectList();
    }

    /** stop | start | crash (kills the main process: Docker restarts it, as after a real crash). */
    public Mono<List<Map<String, Object>>> act(String service, String action) {
        Mono<Void> work = switch (action) {
            case "stop" -> listIds(service)
                    .flatMap(id -> call(HttpMethod.POST, "/containers/" + id + "/stop?t=2", null)).then();
            case "start" -> listIds(service)
                    .flatMap(id -> call(HttpMethod.POST, "/containers/" + id + "/start", null)).then();
            case "crash" -> listIds(service).flatMap(this::killMainProcess).then();
            default -> Mono.error(new IllegalArgumentException("Unknown action " + action));
        };
        return check(service)
                .then(Mono.fromRunnable(() -> log.warn("[lab] docker {} {}", action, service)))
                .then(work)
                .then(containers(service));
    }

    private Mono<Void> killMainProcess(String id) {
        String exec = "{\"Cmd\":[\"sh\",\"-c\",\"kill 1\"],\"AttachStdout\":false,\"AttachStderr\":false}";
        return call(HttpMethod.POST, "/containers/" + id + "/exec", exec)
                .map(body -> String.valueOf(parse(body).get("Id")))
                .flatMap(execId -> call(HttpMethod.POST, "/exec/" + execId + "/start", "{\"Detach\":true}"))
                .then();
    }

    private Flux<String> listIds(String service) {
        String filters = "{\"label\":[\"com.docker.compose.service=" + service + "\"]}";
        String path = "/containers/json?all=true&filters=" + URLEncoder.encode(filters, StandardCharsets.UTF_8);
        return call(HttpMethod.GET, path, null)
                .flatMapMany(body -> Flux.fromIterable(parseList(body)))
                .map(c -> String.valueOf(c.get("Id")));
    }

    private Mono<String> call(HttpMethod method, String path, String body) {
        // Docker refuses a body on some calls (e.g. /start): send no body at all, with Content-Length 0.
        HttpClient.ResponseReceiver<?> request = body == null
                ? docker.headers(h -> h.set("Content-Length", "0")).request(method).uri(path)
                : docker.headers(h -> h.set("Content-Type", "application/json"))
                        .request(method).uri(path).send(ByteBufFlux.fromString(Mono.just(body)));
        return request
                .responseSingle((response, content) -> content.asString().defaultIfEmpty("").flatMap(text -> {
                    int code = response.status().code();
                    // 304 = already stopped / already started: fine for the demo.
                    if (code >= 400) {
                        return Mono.error(new IllegalStateException("Docker API " + code + " on " + path + ": " + text));
                    }
                    return Mono.just(text);
                }));
    }

    private Map<String, Object> parse(String body) {
        try {
            return json.readValue(body, new TypeReference<Map<String, Object>>() { });
        } catch (Exception e) {
            throw new IllegalStateException("Unexpected Docker API answer", e);
        }
    }

    private List<Map<String, Object>> parseList(String body) {
        try {
            return json.readValue(body, new TypeReference<List<Map<String, Object>>>() { });
        } catch (Exception e) {
            throw new IllegalStateException("Unexpected Docker API answer", e);
        }
    }

    private Mono<Void> check(String service) {
        if (!enabled) {
            return Mono.error(new IllegalStateException("Docker control is disabled (lab.docker.enabled=false)"));
        }
        if (!ALLOWED.contains(service)) {
            return Mono.error(new IllegalArgumentException("Service not allowed: " + service));
        }
        return Mono.empty();
    }

    private static Map<String, Object> describe(Map<String, Object> inspect) {
        Map<?, ?> state = (Map<?, ?>) inspect.get("State");
        Map<?, ?> health = state == null ? null : (Map<?, ?>) state.get("Health");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", String.valueOf(inspect.get("Name")).replaceFirst("^/", ""));
        m.put("status", state == null ? "unknown" : String.valueOf(state.get("Status")));
        m.put("health", health == null ? "none" : String.valueOf(health.get("Status")));
        m.put("restartCount", inspect.get("RestartCount") == null ? 0 : inspect.get("RestartCount"));
        m.put("startedAt", state == null ? "" : String.valueOf(state.get("StartedAt")));
        return m;
    }
}
