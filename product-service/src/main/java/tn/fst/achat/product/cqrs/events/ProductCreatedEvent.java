package tn.fst.achat.product.cqrs.events;

/** Fact: a product was created. Stored forever in Axon Server (event store). */
public record ProductCreatedEvent(
        String productId,
        String code,
        String libelle,
        double prix,
        int quantite,
        String categorie) {
}
