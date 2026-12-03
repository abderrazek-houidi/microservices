package tn.fst.achat.product.cqrs.api;

public class ProductViewNotFoundException extends RuntimeException {

    public ProductViewNotFoundException(String id) {
        super("CQRS product not found with id: " + id);
    }
}
