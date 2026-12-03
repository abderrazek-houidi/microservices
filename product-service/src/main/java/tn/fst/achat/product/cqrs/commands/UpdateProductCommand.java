package tn.fst.achat.product.cqrs.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record UpdateProductCommand(
        @TargetAggregateIdentifier String productId,
        String libelle,
        double prix,
        String categorie) {
}
