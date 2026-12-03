package tn.fst.achat.facture.clients;

import java.time.LocalDate;

public record ProduitDto(
        Long idProduit,
        String codeProduit,
        String libelleProduit,
        float prix,
        LocalDate dateCreation,
        LocalDate dateDerniereModification) {
}
