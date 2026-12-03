package tn.fst.achat.product.clients;

public record StockDto(
        Long idStock,
        String libelleStock,
        Integer qte,
        Integer qteMin,
        boolean belowMinimum) {
}
