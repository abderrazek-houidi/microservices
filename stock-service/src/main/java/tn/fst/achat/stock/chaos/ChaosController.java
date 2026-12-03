package tn.fst.achat.stock.chaos;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;

/**
 * Turns simulated failures on and off. A change is applied to every
 * stock-service instance registered in Eureka, so the result does not depend
 * on which replica the load balancer picks.
 */
@RestController
@RequestMapping("/chaos")
@Tag(name = "Chaos", description = "Failure simulation for resilience tests")
@Slf4j
public class ChaosController {

    private final ChaosState chaos;
    private final DiscoveryClient discoveryClient;
    private final RestClient restClient;
    private final String applicationName;
    private final String instanceId;

    public ChaosController(ChaosState chaos, DiscoveryClient discoveryClient, RestClient.Builder restClientBuilder,
                           @Value("${spring.application.name}") String applicationName,
                           @Value("${eureka.instance.instance-id:${spring.application.name}}") String instanceId) {
        this.chaos = chaos;
        this.discoveryClient = discoveryClient;
        this.restClient = restClientBuilder.build();
        this.applicationName = applicationName;
        this.instanceId = instanceId;
    }

    @GetMapping
    @Operation(summary = "Current simulated failure of this instance")
    public Map<String, Object> state() {
        return describe();
    }

    @PostMapping
    @Operation(summary = "Simulate a failure: DOWN, SLOW (with delayMs) or CORRUPT")
    public Map<String, Object> enable(@RequestParam ChaosMode mode,
                                      @RequestParam(defaultValue = "6000") long delayMs,
                                      @RequestParam(defaultValue = "true") boolean propagate) {
        chaos.set(mode, delayMs);
        log.warn("[chaos] mode set to {} (delay {} ms)", mode, delayMs);
        Map<String, Object> result = describe();
        if (propagate) {
            result.put("propagatedTo", propagate("?mode=" + mode + "&delayMs=" + delayMs + "&propagate=false", false));
        }
        return result;
    }

    @DeleteMapping
    @Operation(summary = "Back to normal behaviour")
    public Map<String, Object> reset(@RequestParam(defaultValue = "true") boolean propagate) {
        chaos.reset();
        log.info("[chaos] reset to normal");
        Map<String, Object> result = describe();
        if (propagate) {
            result.put("propagatedTo", propagate("?propagate=false", true));
        }
        return result;
    }

    private List<String> propagate(String query, boolean delete) {
        List<String> reached = new ArrayList<>();
        for (ServiceInstance other : discoveryClient.getInstances(applicationName)) {
            if (instanceId.equals(other.getInstanceId())) {
                continue;
            }
            String url = other.getUri() + "/chaos" + query;
            try {
                if (delete) {
                    restClient.delete().uri(url).retrieve().toBodilessEntity();
                } else {
                    restClient.post().uri(url).retrieve().toBodilessEntity();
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
        state.put("instance", instanceId);
        state.put("mode", chaos.getMode());
        state.put("delayMs", chaos.getDelayMs());
        return state;
    }
}
