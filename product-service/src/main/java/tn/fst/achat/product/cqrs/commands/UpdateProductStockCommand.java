package tn.fst.achat.product.cqrs.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

/** Stock movement: positive delta = reception, negative delta = consumption. */
public record UpdateProductStockCommand(
        @TargetAggregateIdentifier String productId,
        int delta,
        String reason) {
}
