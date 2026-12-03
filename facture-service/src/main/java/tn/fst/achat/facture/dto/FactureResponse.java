package tn.fst.achat.facture.dto;

import java.time.LocalDate;
import java.util.List;

import tn.fst.achat.facture.clients.FournisseurDto;

public record FactureResponse(
        Long idFacture,
        float montantRemise,
        float montantFacture,
        LocalDate dateCreationFacture,
        LocalDate dateDerniereModificationFacture,
        Boolean archivee,
        List<Line> detailsFacture,
        Long fournisseurId,
        FournisseurDto fournisseur,
        String fournisseurStatus,
        String fournisseurMessage) {

    public record Line(
            Long idDetailFacture,
            Integer qteCommandee,
            float prixTotalDetail,
            Integer pourcentageRemise,
            float montantRemise,
            Product produit) {
    }

    public record Product(Long idProduit, String codeProduit, String libelleProduit, float prix) {
    }
}
