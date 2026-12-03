package tn.fst.achat.product.cqrs.queries;

/** Read side query; {@code search} is optional (code or label). */
public record GetAllProductsQuery(String search) {
}
