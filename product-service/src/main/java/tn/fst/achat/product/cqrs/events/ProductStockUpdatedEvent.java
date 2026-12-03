package tn.fst.achat.product.cqrs.events;

public record ProductStockUpdatedEvent(
        String productId,
        int previousQuantite,
        int newQuantite,
        String reason) {
}
