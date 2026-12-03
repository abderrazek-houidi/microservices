package tn.fst.achat.product.cqrs.queries;

import java.time.Instant;

public record ProductViewDto(
        String productId,
        String code,
        String libelle,
        double prix,
        int quantite,
        String categorie,
        long version,
        Instant lastUpdated) {

    public static ProductViewDto of(ProductView v) {
        return new ProductViewDto(v.getProductId(), v.getCode(), v.getLibelle(), v.getPrix(), v.getQuantite(),
                v.getCategorie(), v.getVersion(), v.getLastUpdated());
    }
}
