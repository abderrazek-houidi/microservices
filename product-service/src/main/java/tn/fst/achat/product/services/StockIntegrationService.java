package tn.fst.achat.product.services;

import org.springframework.stereotype.Service;

import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.product.clients.StockClient;
import tn.fst.achat.product.clients.StockDto;
import tn.fst.achat.product.exceptions.InvalidStockResponseException;
import tn.fst.achat.product.exceptions.StockNotFoundException;
import tn.fst.achat.product.resilience.FailureReason;
import tn.fst.achat.product.resilience.StockLookup;

/**
 * Every call from product-service to stock-service goes through this class.
 *
 * <p>Order of the Resilience4j decorators: Retry( CircuitBreaker( call ) ).
 * Each attempt is recorded by the circuit breaker; once it is OPEN, calls fail
 * immediately and the fallback answers. Settings are in config-repo/product-service.yml.
 */
@Service
@Slf4j
public class StockIntegrationService {

    static final String STOCK_SERVICE = "stockService";

    private final StockClient stockClient;
    private final MeterRegistry meterRegistry;

    public StockIntegrationService(StockClient stockClient, MeterRegistry meterRegistry) {
        this.stockClient = stockClient;
        this.meterRegistry = meterRegistry;
    }

    @Retry(name = STOCK_SERVICE, fallbackMethod = "stockFallback")
    @CircuitBreaker(name = STOCK_SERVICE)
    public StockLookup lookupStock(Long stockId) {
        StockDto stock;
        try {
            stock = stockClient.getStock(stockId);
        } catch (FeignException.NotFound e) {
            // Business answer, not a failure: ignored by the retry and the circuit breaker.
            throw new StockNotFoundException(stockId);
        }
        validate(stockId, stock);
        return StockLookup.available(stock);
    }

    /** A 404 is a normal business answer: let it through instead of degrading. */
    public StockLookup stockFallback(Long stockId, StockNotFoundException e) {
        throw e;
    }

    /** Degraded answer when stock-service fails (down, slow, wrong data, network...). */
    public StockLookup stockFallback(Long stockId, Throwable t) {
        FailureReason reason = FailureReason.of(t);
        log.warn("Fallback for stock {}: {} ({}: {})", stockId, reason, t.getClass().getSimpleName(), t.getMessage());
        meterRegistry.counter("achat.stock.fallbacks", "reason", reason.name()).increment();
        return StockLookup.unavailable(reason.name(), reason.description());
    }

    /** Rejects incorrect or corrupted responses so they are handled like failures. */
    private static void validate(Long stockId, StockDto stock) {
        if (stock == null) {
            throw new InvalidStockResponseException(stockId, "empty body");
        }
        if (stock.idStock() == null || !stock.idStock().equals(stockId)) {
            throw new InvalidStockResponseException(stockId, "unexpected id " + stock.idStock());
        }
        if (stock.libelleStock() == null || stock.libelleStock().isBlank()) {
            throw new InvalidStockResponseException(stockId, "missing label");
        }
        if (stock.qte() == null || stock.qte() < 0 || stock.qteMin() == null || stock.qteMin() < 0) {
            throw new InvalidStockResponseException(stockId, "negative or missing quantity");
        }
    }
}
