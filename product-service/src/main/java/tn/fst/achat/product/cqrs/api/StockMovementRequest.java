package tn.fst.achat.product.cqrs.api;

public record StockMovementRequest(int delta, String reason) {
}
