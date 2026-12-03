package tn.fst.achat.facture.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record DetailFactureRequest(
        @NotNull Long produitId,
        @NotNull @Positive Integer qteCommandee,
        @PositiveOrZero @Max(100) Integer pourcentageRemise) {
}
