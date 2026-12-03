package tn.fst.achat.facture.services;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.facture.clients.FournisseurClient;
import tn.fst.achat.facture.clients.ProduitClient;
import tn.fst.achat.facture.clients.ProduitDto;
import tn.fst.achat.facture.exceptions.DependencyUnavailableException;
import tn.fst.achat.facture.exceptions.FournisseurNotFoundException;
import tn.fst.achat.facture.exceptions.ProduitNotFoundException;

/**
 * Calls from facture-service to product-service and fournisseur-service,
 * protected by Retry + CircuitBreaker (settings: config-repo/facture-service.yml).
 */
@Service
@Slf4j
public class RemoteServices {

    private final ProduitClient produitClient;
    private final FournisseurClient fournisseurClient;
    private final MeterRegistry meterRegistry;

    public RemoteServices(ProduitClient produitClient, FournisseurClient fournisseurClient,
                          MeterRegistry meterRegistry) {
        this.produitClient = produitClient;
        this.fournisseurClient = fournisseurClient;
        this.meterRegistry = meterRegistry;
    }

    // ------------------------------------------------------------ product-service

    /** Products needed to price invoice lines, by id. */
    @Retry(name = "productService", fallbackMethod = "produitsFallback")
    @CircuitBreaker(name = "productService")
    public Map<Long, ProduitDto> getProduits(Collection<Long> ids) {
        List<ProduitDto> produits = produitClient.getProduits(ids);
        Map<Long, ProduitDto> byId = produits.stream()
                .collect(Collectors.toMap(ProduitDto::idProduit, Function.identity()));
        Set<Long> missing = new HashSet<>(ids);
        missing.removeAll(byId.keySet());
        if (!missing.isEmpty()) {
            throw new ProduitNotFoundException(missing);
        }
        return byId;
    }

    public Map<Long, ProduitDto> produitsFallback(Collection<Long> ids, ProduitNotFoundException e) {
        throw e;
    }

    /** Without prices an invoice cannot be computed: refuse cleanly (503) instead of guessing. */
    public Map<Long, ProduitDto> produitsFallback(Collection<Long> ids, Throwable t) {
        log.warn("product-service unavailable ({}): {}", t.getClass().getSimpleName(), t.getMessage());
        meterRegistry.counter("achat.remote.fallbacks", "target", "product-service").increment();
        throw new DependencyUnavailableException(
                "product-service is unavailable: invoice lines cannot be priced right now, please retry later");
    }

    // ------------------------------------------------------------ fournisseur-service

    @Retry(name = "fournisseurService", fallbackMethod = "fournisseurFallback")
    @CircuitBreaker(name = "fournisseurService")
    public FournisseurLookup lookupFournisseur(Long id) {
        try {
            return FournisseurLookup.available(fournisseurClient.getFournisseur(id));
        } catch (FeignException.NotFound e) {
            throw new FournisseurNotFoundException(id);
        }
    }

    public FournisseurLookup fournisseurFallback(Long id, FournisseurNotFoundException e) {
        throw e;
    }

    public FournisseurLookup fournisseurFallback(Long id, Throwable t) {
        log.warn("fournisseur-service unavailable ({}): {}", t.getClass().getSimpleName(), t.getMessage());
        meterRegistry.counter("achat.remote.fallbacks", "target", "fournisseur-service").increment();
        return FournisseurLookup.unavailable("fournisseur-service is unavailable, supplier details not loaded");
    }
}
