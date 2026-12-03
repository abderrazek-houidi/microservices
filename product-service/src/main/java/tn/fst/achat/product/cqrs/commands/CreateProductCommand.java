package tn.fst.achat.product.cqrs.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Write side: asks the aggregate to create a product. */
public record CreateProductCommand(
        @TargetAggregateIdentifier String productId,
        String code,
        String libelle,
        double prix,
        int quantite,
        String categorie) {
}
