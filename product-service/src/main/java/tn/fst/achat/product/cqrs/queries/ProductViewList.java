package tn.fst.achat.product.cqrs.queries;

import java.util.List;

/**
 * Query result wrapper: Axon serializes query responses with Jackson, and a bare
 * List would lose its element type on the way back.
 */
public record ProductViewList(List<ProductViewDto> items) {
}
