package tn.fst.achat.product.exceptions;

/** stock-service answered, but with data that cannot be trusted (incorrect response). */
public class InvalidStockResponseException extends RuntimeException {

    public InvalidStockResponseException(Long stockId, String reason) {
        super("Invalid response from stock-service for stock " + stockId + ": " + reason);
    }
}
