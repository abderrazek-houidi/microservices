package tn.fst.achat.facture.dto;

import java.time.LocalDate;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * When {@code detailsFacture} is given, amounts are computed from product-service prices
 * and the {@code montant*} fields are ignored.
 */
public record FactureRequest(
        @PositiveOrZero float montantRemise,
        @PositiveOrZero float montantFacture,
        LocalDate dateCreationFacture,
        LocalDate dateDerniereModificationFacture,
        Boolean archivee,
        Long fournisseurId,
        List<@Valid DetailFactureRequest> detailsFacture) {
}
