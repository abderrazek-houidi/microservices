package tn.fst.achat.product.cqrs.commands;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record DeleteProductCommand(@TargetAggregateIdentifier String productId) {
}
