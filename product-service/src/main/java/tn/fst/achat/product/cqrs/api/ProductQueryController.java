package tn.fst.achat.product.cqrs.api;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.axonframework.eventsourcing.eventstore.EventStore;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import tn.fst.achat.product.cqrs.queries.GetAllProductsQuery;
import tn.fst.achat.product.cqrs.queries.GetProductByIdQuery;
import tn.fst.achat.product.cqrs.queries.ProductViewDto;
import tn.fst.achat.product.cqrs.queries.ProductViewList;

/** Read side of CQRS: only sends queries (answered by ProductProjection from the read model). */
@RestController
@RequestMapping("/cqrs/products")
@Tag(name = "CQRS - Queries", description = "Read side: queries answered by the projection")
public class ProductQueryController {

    private final QueryGateway queryGateway;
    private final EventStore eventStore;

    public ProductQueryController(QueryGateway queryGateway, EventStore eventStore) {
        this.queryGateway = queryGateway;
        this.eventStore = eventStore;
    }

    @GetMapping
    @Operation(summary = "GetAllProductsQuery")
    public List<ProductViewDto> all(@RequestParam(required = false) String search) {
        return queryGateway.query(new GetAllProductsQuery(search),
                ResponseTypes.instanceOf(ProductViewList.class)).join().items();
    }

    @GetMapping("/{id}")
    @Operation(summary = "GetProductByIdQuery")
    public ProductViewDto one(@PathVariable String id) {
        Optional<ProductViewDto> result = queryGateway.query(new GetProductByIdQuery(id),
                ResponseTypes.optionalInstanceOf(ProductViewDto.class)).join();
        return result.orElseThrow(() -> new ProductViewNotFoundException(id));
    }

    /** Event sourcing: the full history of a product, read from the event store (Axon Server). */
    @GetMapping("/{id}/events")
    @Operation(summary = "Event history of a product (event store)")
    public List<Map<String, Object>> events(@PathVariable String id) {
        return eventStore.readEvents(id).asStream()
                .map(e -> Map.<String, Object>of(
                        "sequence", e.getSequenceNumber(),
                        "type", e.getPayloadType().getSimpleName(),
                        "timestamp", e.getTimestamp().toString(),
                        "payload", e.getPayload()))
                .toList();
    }
}
