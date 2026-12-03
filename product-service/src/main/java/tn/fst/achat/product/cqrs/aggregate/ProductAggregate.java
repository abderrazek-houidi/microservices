package tn.fst.achat.product.cqrs.aggregate;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;
import static org.axonframework.modelling.command.AggregateLifecycle.markDeleted;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

import tn.fst.achat.product.cqrs.commands.CreateProductCommand;
import tn.fst.achat.product.cqrs.commands.DeleteProductCommand;
import tn.fst.achat.product.cqrs.commands.UpdateProductCommand;
import tn.fst.achat.product.cqrs.commands.UpdateProductStockCommand;
import tn.fst.achat.product.cqrs.events.ProductCreatedEvent;
import tn.fst.achat.product.cqrs.events.ProductDeletedEvent;
import tn.fst.achat.product.cqrs.events.ProductStockUpdatedEvent;
import tn.fst.achat.product.cqrs.events.ProductUpdatedEvent;

/**
 * Write model. Command handlers check the business rules and emit events;
 * event sourcing handlers rebuild the state from those events (the aggregate
 * is never stored as a row: its state is the sum of its events in Axon Server).
 */
@Aggregate
public class ProductAggregate {

    @AggregateIdentifier
    private String productId;
    private double prix;
    private int quantite;

    /** Required by Axon to rebuild the aggregate from its events. */
    protected ProductAggregate() {
    }

    @CommandHandler
    public ProductAggregate(CreateProductCommand command) {
        requireText(command.code(), "code");
        requireText(command.libelle(), "libelle");
        requirePositivePrice(command.prix());
        if (command.quantite() < 0) {
            throw new IllegalArgumentException("Initial stock cannot be negative");
        }
        apply(new ProductCreatedEvent(command.productId(), command.code().trim(), command.libelle().trim(),
                command.prix(), command.quantite(), command.categorie()));
    }

    @CommandHandler
    public void handle(UpdateProductCommand command) {
        requireText(command.libelle(), "libelle");
        requirePositivePrice(command.prix());
        apply(new ProductUpdatedEvent(productId, command.libelle().trim(), command.prix(), command.categorie()));
    }

    @CommandHandler
    public void handle(UpdateProductStockCommand command) {
        if (command.delta() == 0) {
            throw new IllegalArgumentException("Stock movement must not be zero");
        }
        int newQuantite = quantite + command.delta();
        if (newQuantite < 0) {
            throw new IllegalArgumentException("Insufficient stock: " + quantite + " available, "
                    + (-command.delta()) + " requested");
        }
        apply(new ProductStockUpdatedEvent(productId, quantite, newQuantite, command.reason()));
    }

    @CommandHandler
    public void handle(DeleteProductCommand command) {
        if (quantite > 0) {
            throw new IllegalArgumentException("Cannot delete a product that still has " + quantite + " units in stock");
        }
        apply(new ProductDeletedEvent(productId));
    }

    @EventSourcingHandler
    public void on(ProductCreatedEvent event) {
        this.productId = event.productId();
        this.prix = event.prix();
        this.quantite = event.quantite();
    }

    @EventSourcingHandler
    public void on(ProductUpdatedEvent event) {
        this.prix = event.prix();
    }

    @EventSourcingHandler
    public void on(ProductStockUpdatedEvent event) {
        this.quantite = event.newQuantite();
    }

    @EventSourcingHandler
    public void on(ProductDeletedEvent event) {
        markDeleted();
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
    }

    private static void requirePositivePrice(double prix) {
        if (prix <= 0) {
            throw new IllegalArgumentException("Price must be greater than 0");
        }
    }
}
