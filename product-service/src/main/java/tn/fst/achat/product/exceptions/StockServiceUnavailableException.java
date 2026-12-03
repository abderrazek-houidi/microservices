package tn.fst.achat.product.exceptions;

/** An operation needs stock-service, and stock-service cannot answer right now. */
public class StockServiceUnavailableException extends RuntimeException {

    public StockServiceUnavailableException(String message) {
        super(message);
    }
}
