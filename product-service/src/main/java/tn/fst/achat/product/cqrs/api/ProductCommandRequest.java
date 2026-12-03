package tn.fst.achat.product.cqrs.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

public record ProductCommandRequest(
        @NotBlank String code,
        @NotBlank String libelle,
        @Positive double prix,
        @PositiveOrZero int quantite,
        String categorie) {
}
