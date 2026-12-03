package tn.fst.achat.product.dto;

import jakarta.validation.constraints.NotBlank;

public record CategorieProduitRequest(
        @NotBlank String codeCategorie,
        @NotBlank String libelleCategorie) {
}
