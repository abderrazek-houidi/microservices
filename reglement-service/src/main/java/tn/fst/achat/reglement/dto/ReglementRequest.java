package tn.fst.achat.reglement.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * On creation {@code montantRestant} and {@code payee} are computed from the invoice
 * (fetched from facture-service); the values sent are ignored.
 */
public record ReglementRequest(
        @PositiveOrZero float montantPaye,
        @PositiveOrZero float montantRestant,
        Boolean payee,
        @NotNull LocalDate dateReglement,
        @Positive Long factureId) {
}
