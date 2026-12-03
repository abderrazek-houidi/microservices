package tn.fst.achat.gateway;

import java.time.Instant;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Target of the gateway circuit breakers: when a downstream service is down or
 * too slow, the client gets a clear 503 instead of a raw connection error.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/{service}")
    public ResponseEntity<Map<String, Object>> fallback(@PathVariable String service) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "service", service,
                "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
                "message", service + " is currently unavailable, please try again later",
                "fallback", true,
                "timestamp", Instant.now().toString()));
    }
}
