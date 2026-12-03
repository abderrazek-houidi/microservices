package tn.fst.achat.stock.dto;

public record StockResponse(
        Long idStock,
        String libelleStock,
        Integer qte,
        Integer qteMin,
        boolean belowMinimum) {
}
