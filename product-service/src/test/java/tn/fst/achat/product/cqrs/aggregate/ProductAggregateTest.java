package tn.fst.achat.product.cqrs.aggregate;

import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import tn.fst.achat.product.cqrs.commands.CreateProductCommand;
import tn.fst.achat.product.cqrs.commands.DeleteProductCommand;
import tn.fst.achat.product.cqrs.commands.UpdateProductCommand;
import tn.fst.achat.product.cqrs.commands.UpdateProductStockCommand;
import tn.fst.achat.product.cqrs.events.ProductCreatedEvent;
import tn.fst.achat.product.cqrs.events.ProductDeletedEvent;
import tn.fst.achat.product.cqrs.events.ProductStockUpdatedEvent;
import tn.fst.achat.product.cqrs.events.ProductUpdatedEvent;

/** Business rules of the CQRS write model, tested with Axon's given / when / then fixture. */
class ProductAggregateTest {

    private static final String ID = "p-1";
    private static final ProductCreatedEvent CREATED =
            new ProductCreatedEvent(ID, "LAP-1", "Laptop", 1200, 10, "IT");

    private FixtureConfiguration<ProductAggregate> fixture;

    @BeforeEach
    void setUp() {
        fixture = new AggregateTestFixture<>(ProductAggregate.class);
    }

    @Test
    void createProductEmitsCreatedEvent() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(ID, " LAP-1 ", " Laptop ", 1200, 10, "IT"))
                .expectSuccessfulHandlerExecution()
                .expectEvents(CREATED);
    }

    @Test
    void createProductRejectsZeroPrice() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(ID, "LAP-1", "Laptop", 0, 10, "IT"))
                .expectException(IllegalArgumentException.class)
                .expectNoEvents();
    }

    @Test
    void createProductRejectsNegativeStockAndMissingLabel() {
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(ID, "LAP-1", "Laptop", 10, -1, "IT"))
                .expectException(IllegalArgumentException.class);
        fixture.givenNoPriorActivity()
                .when(new CreateProductCommand(ID, "LAP-1", " ", 10, 1, "IT"))
                .expectExceptionMessage("libelle is required");
    }

    @Test
    void updateProductEmitsUpdatedEvent() {
        fixture.given(CREATED)
                .when(new UpdateProductCommand(ID, "Laptop Pro", 1500, "IT"))
                .expectEvents(new ProductUpdatedEvent(ID, "Laptop Pro", 1500, "IT"));
    }

    @Test
    void stockMovementKeepsTrackOfQuantity() {
        fixture.given(CREATED, new ProductStockUpdatedEvent(ID, 10, 7, "order"))
                .when(new UpdateProductStockCommand(ID, 5, "reception"))
                .expectEvents(new ProductStockUpdatedEvent(ID, 7, 12, "reception"));
    }

    @Test
    void stockCannotGoNegative() {
        fixture.given(CREATED)
                .when(new UpdateProductStockCommand(ID, -11, "too much"))
                .expectException(IllegalArgumentException.class)
                .expectExceptionMessage("Insufficient stock: 10 available, 11 requested");
    }

    @Test
    void zeroStockMovementIsRejected() {
        fixture.given(CREATED)
                .when(new UpdateProductStockCommand(ID, 0, "nothing"))
                .expectException(IllegalArgumentException.class);
    }

    @Test
    void productWithStockCannotBeDeleted() {
        fixture.given(CREATED)
                .when(new DeleteProductCommand(ID))
                .expectException(IllegalArgumentException.class)
                .expectNoEvents();
    }

    @Test
    void emptyProductCanBeDeleted() {
        fixture.given(CREATED, new ProductStockUpdatedEvent(ID, 10, 0, "clearance"))
                .when(new DeleteProductCommand(ID))
                .expectEvents(new ProductDeletedEvent(ID))
                .expectMarkedDeleted();
    }
}
