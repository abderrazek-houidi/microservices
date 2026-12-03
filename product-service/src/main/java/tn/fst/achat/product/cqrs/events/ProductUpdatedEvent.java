package tn.fst.achat.product.cqrs.events;

public record ProductUpdatedEvent(
        String productId,
        String libelle,
        double prix,
        String categorie) {
}
