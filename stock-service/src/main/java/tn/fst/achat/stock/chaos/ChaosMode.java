package tn.fst.achat.stock.chaos;

/** Failure simulated by stock-service, used to demonstrate resilience in its callers. */
public enum ChaosMode {
    /** Normal behaviour. */
    NONE,
    /** Every /stocks call answers 503 (service unavailable). */
    DOWN,
    /** Every /stocks call is delayed (response time failure). */
    SLOW,
    /** Every /stocks call answers 200 with corrupted data (incorrect response). */
    CORRUPT
}
