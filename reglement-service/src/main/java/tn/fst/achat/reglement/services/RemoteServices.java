package tn.fst.achat.reglement.services;

import org.springframework.stereotype.Service;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.reglement.clients.FactureClient;
import tn.fst.achat.reglement.clients.FactureDto;
import tn.fst.achat.reglement.exceptions.DependencyUnavailableException;
import tn.fst.achat.reglement.exceptions.FactureNotFoundException;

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

    /** Total invoiced between two dates, needed for the recovery rate. */
    @Retry(name = "factureService", fallbackMethod = "totalFallback")
    @CircuitBreaker(name = "factureService")
    public double getTotalFactures(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        return factureClient.getTotal(startDate, endDate);
    }

    public double totalFallback(java.time.LocalDate startDate, java.time.LocalDate endDate, Throwable t) {
        log.warn("facture-service unavailable ({}): {}", t.getClass().getSimpleName(), t.getMessage());
        meterRegistry.counter("achat.remote.fallbacks", "target", "facture-service").increment();
        throw new DependencyUnavailableException(
                "facture-service is unavailable: the recovery rate cannot be computed right now");
    }
}
