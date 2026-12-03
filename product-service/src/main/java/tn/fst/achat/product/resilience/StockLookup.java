package tn.fst.achat.product.resilience;

import tn.fst.achat.product.clients.StockDto;

/**
 * Result of a call to stock-service: either the stock, or the degraded answer
 * produced by the fallback.
 *
 * @param status  AVAILABLE or UNAVAILABLE
 * @param reason  short failure code (TIMEOUT, CIRCUIT_OPEN, ...) when unavailable
 * @param message human-readable explanation when unavailable
 */
public record StockLookup(StockDto stock, String status, String reason, String message) {

    public static StockLookup available(StockDto stock) {
        return new StockLookup(stock, "AVAILABLE", null, null);
    }

    public static StockLookup unavailable(String reason, String message) {
        return new StockLookup(null, "UNAVAILABLE", reason, message);
    }

    public boolean isAvailable() {
        return "AVAILABLE".equals(status);
    }
}
