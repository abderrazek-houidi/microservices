package tn.fst.achat.operateur.services;

import org.springframework.stereotype.Service;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.operateur.clients.FactureClient;
import tn.fst.achat.operateur.clients.FactureDto;
import tn.fst.achat.operateur.exceptions.DependencyUnavailableException;
import tn.fst.achat.operateur.exceptions.FactureNotFoundException;

/**
 * Calls to facture-service, protected by Retry + CircuitBreaker
 * (settings in config-repo/<service>.yml).
 */
@Service
@Slf4j
public class RemoteServices {

    private final FactureClient factureClient;
    private final MeterRegistry meterRegistry;

    public RemoteServices(FactureClient factureClient, MeterRegistry meterRegistry) {
        this.factureClient = factureClient;
        this.meterRegistry = meterRegistry;
    }

    @Retry(name = "factureService", fallbackMethod = "factureFallback")
    @CircuitBreaker(name = "factureService")
    public FactureDto getFacture(Long id) {
        try {
            return factureClient.getFacture(id);
        } catch (FeignException.NotFound e) {
            throw new FactureNotFoundException(id);
        }
    }

    public FactureDto factureFallback(Long id, FactureNotFoundException e) {
        throw e;
    }

    public FactureDto factureFallback(Long id, Throwable t) {
        log.warn("facture-service unavailable ({}): {}", t.getClass().getSimpleName(), t.getMessage());
        meterRegistry.counter("achat.remote.fallbacks", "target", "facture-service").increment();
        throw new DependencyUnavailableException(
                "facture-service is unavailable: the invoice cannot be verified right now, please retry later");
    }
}
