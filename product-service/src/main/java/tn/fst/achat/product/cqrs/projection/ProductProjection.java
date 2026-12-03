package tn.fst.achat.product.cqrs.projection;

import java.time.Instant;
import java.util.Optional;

import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.eventhandling.Timestamp;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;
import tn.fst.achat.product.cqrs.events.ProductCreatedEvent;
import tn.fst.achat.product.cqrs.events.ProductDeletedEvent;
import tn.fst.achat.product.cqrs.events.ProductStockUpdatedEvent;
import tn.fst.achat.product.cqrs.events.ProductUpdatedEvent;
import tn.fst.achat.product.cqrs.queries.GetAllProductsQuery;
import tn.fst.achat.product.cqrs.queries.GetProductByIdQuery;
import tn.fst.achat.product.cqrs.queries.ProductView;
import tn.fst.achat.product.cqrs.queries.ProductViewDto;
import tn.fst.achat.product.cqrs.queries.ProductViewList;

/**
 * Read side. {@code @EventHandler}s project the events into the MySQL read model;
 * {@code @QueryHandler}s answer the queries from that read model only.
 * The processing position (token) is stored in MySQL, so with two replicas each
 * event is projected once.
 */
@Component
@ProcessingGroup("product-projection")
@Slf4j
public class ProductProjection {

    private final ProductViewRepository repository;

    public ProductProjection(ProductViewRepository repository) {
        this.repository = repository;
    }

    // ------------------------------------------------------------ events -> read model

    @EventHandler
    public void on(ProductCreatedEvent event, @Timestamp Instant timestamp) {
        ProductView view = new ProductView();
        view.setProductId(event.productId());
        view.setCode(event.code());
        view.setLibelle(event.libelle());
        view.setPrix(event.prix());
        view.setQuantite(event.quantite());
        view.setCategorie(event.categorie());
        view.setVersion(0);
        view.setLastUpdated(timestamp);
        repository.save(view);
        log.info("[projection] product {} created", event.productId());
    }

    @EventHandler
    public void on(ProductUpdatedEvent event, @Timestamp Instant timestamp) {
        repository.findById(event.productId()).ifPresent(view -> {
            view.setLibelle(event.libelle());
            view.setPrix(event.prix());
            view.setCategorie(event.categorie());
            touch(view, timestamp);
        });
    }

    @EventHandler
    public void on(ProductStockUpdatedEvent event, @Timestamp Instant timestamp) {
        repository.findById(event.productId()).ifPresent(view -> {
            view.setQuantite(event.newQuantite());
            touch(view, timestamp);
        });
    }

    @EventHandler
    public void on(ProductDeletedEvent event) {
        repository.deleteById(event.productId());
        log.info("[projection] product {} deleted", event.productId());
    }

    private void touch(ProductView view, Instant timestamp) {
        view.setVersion(view.getVersion() + 1);
        view.setLastUpdated(timestamp);
        repository.save(view);
    }

    // ------------------------------------------------------------ queries

    @QueryHandler
    public ProductViewList handle(GetAllProductsQuery query) {
        String search = query.search() == null || query.search().isBlank() ? null : query.search().trim();
        return new ProductViewList(repository.search(search).stream().map(ProductViewDto::of).toList());
    }

    @QueryHandler
    public Optional<ProductViewDto> handle(GetProductByIdQuery query) {
        return repository.findById(query.productId()).map(ProductViewDto::of);
    }
}
