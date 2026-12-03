package tn.fst.achat.product.dto;

import java.time.LocalDate;

import tn.fst.achat.product.clients.StockDto;

/**
 * @param stock       stock details fetched from stock-service (only on single-product reads)
 * @param stockStatus NOT_ASSIGNED, AVAILABLE or UNAVAILABLE (stock-service could not answer)
 */
public record ProduitResponse(
        Long idProduit,
        String codeProduit,
        String libelleProduit,
        float prix,
        LocalDate dateCreation,
        LocalDate dateDerniereModification,
        Long stockId,
        Long categorieProduitId,
        String categorieLibelle,
        StockDto stock,
        String stockStatus) {
}
