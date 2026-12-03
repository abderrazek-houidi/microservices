package tn.fst.achat.product.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

public record ProduitRequest(
        @NotBlank String codeProduit,
        @NotBlank String libelleProduit,
        @PositiveOrZero float prix,
        LocalDate dateCreation,
        LocalDate dateDerniereModification,
        Long categorieProduitId) {
}
