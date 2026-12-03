package tn.fst.achat.product.chaos;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.context.environment.EnvironmentChangeEvent;
import org.springframework.context.ApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.product.config.StockClientProperties;

/**
 * Network failure simulation: pushes a wrong stock-service URL into the
 * configuration of every product-service instance, exactly as a bad value
 * from the config server would (same property, same refresh mechanism).
 */
@RestController
@RequestMapping("/chaos/network")
@Tag(name = "Chaos", description = "Failure simulation for resilience tests")
@Slf4j
public class NetworkChaosController {

    private static final String SOURCE = "chaos-overrides";
    private static final String KEY = "clients.stock-service.url-override";

    private final ConfigurableEnvironment environment;
    private final ApplicationContext context;
    private final StockClientProperties properties;
    private final DiscoveryClient discoveryClient;
    private final RestClient restClient;
    private final String applicationName;
    private final String instanceId;

    public NetworkChaosController(ConfigurableEnvironment environment, ApplicationContext context,
                                  StockClientProperties properties, DiscoveryClient discoveryClient,
                                  RestClient.Builder restClientBuilder,
                                  @Value("${spring.application.name}") String applicationName,
                                  @Value("${eureka.instance.instance-id:${spring.application.name}}") String instanceId) {
        this.environment = environment;
        this.context = context;
        this.properties = properties;
        this.discoveryClient = discoveryClient;
        this.restClient = restClientBuilder.build();
        this.applicationName = applicationName;
        this.instanceId = instanceId;
    }

    @GetMapping
    @Operation(summary = "URL currently used to call stock-service")
    public Map<String, Object> state() {
        return describe();
    }

    @PostMapping
    @Operation(summary = "Misconfigure the stock-service URL (e.g. http://stock-servise or http://10.255.255.1:8083)")
    public Map<String, Object> misconfigure(@RequestParam String url,
                                            @RequestParam(defaultValue = "true") boolean propagate) {
        apply(url);
        Map<String, Object> result = describe();
        if (propagate) {
            result.put("propagatedTo", propagate(false, url));
        }
        return result;
    }

    @DeleteMapping
    @Operation(summary = "Restore the correct configuration (Eureka name, load balanced)")
    public Map<String, Object> restore(@RequestParam(defaultValue = "true") boolean propagate) {
        apply(null);
        Map<String, Object> result = describe();
        if (propagate) {
            result.put("propagatedTo", propagate(true, null));
        }
        return result;
    }

    private void apply(String url) {
        Map<String, Object> values = new HashMap<>();
        if (url != null) {
            values.put(KEY, url);
        }
        environment.getPropertySources().remove(SOURCE);
        if (!values.isEmpty()) {
            environment.getPropertySources().addFirst(new MapPropertySource(SOURCE, values));
        }
        // Same event as POST /actuator/refresh: @ConfigurationProperties beans are rebound.
        context.publishEvent(new EnvironmentChangeEvent(context, Set.of(KEY)));
        log.warn("[chaos] stock-service URL is now {}", url == null ? "lb://stock-service (default)" : url);
    }

    private List<String> propagate(boolean delete, String url) {
        List<String> reached = new ArrayList<>();
        for (ServiceInstance other : discoveryClient.getInstances(applicationName)) {
            if (instanceId.equals(other.getInstanceId())) {
                continue;
            }
            UriComponentsBuilder uri = UriComponentsBuilder.fromUri(other.getUri()).path("/chaos/network")
                    .queryParam("propagate", false);
            try {
                if (delete) {
                    restClient.delete().uri(uri.build().toUri()).retrieve().toBodilessEntity();
                } else {
                    restClient.post().uri(uri.queryParam("url", url).build().toUri()).retrieve().toBodilessEntity();
                }
                reached.add(other.getInstanceId());
            } catch (Exception e) {
                log.warn("[chaos] could not reach {}: {}", other.getInstanceId(), e.getMessage());
            }
        }
        return reached;
    }

    private Map<String, Object> describe() {
        Map<String, Object> state = new LinkedHashMap<>();
        String override = properties.getUrlOverride();
        state.put("instance", instanceId);
        state.put("stockServiceUrl", override == null || override.isBlank() ? "lb://stock-service" : override);
        state.put("misconfigured", override != null && !override.isBlank());
        return state;
    }
}
