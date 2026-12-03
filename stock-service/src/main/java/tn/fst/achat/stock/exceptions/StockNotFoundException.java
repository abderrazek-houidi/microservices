package tn.fst.achat.stock.exceptions;

public class StockNotFoundException extends RuntimeException {

    public StockNotFoundException(Long stockId) {
        super("Stock not found with id: " + stockId);
    }
}
