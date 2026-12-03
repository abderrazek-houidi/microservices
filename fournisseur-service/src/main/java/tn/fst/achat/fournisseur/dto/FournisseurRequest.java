package tn.fst.achat.fournisseur.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import tn.fst.achat.fournisseur.entities.CategorieFournisseur;

/** {@code detailFournisseur} is required on creation and may be omitted on update. */
public record FournisseurRequest(
        @NotBlank String code,
        @NotBlank String libelle,
        @NotNull CategorieFournisseur categorieFournisseur,
        @Valid DetailFournisseurRequest detailFournisseur) {
}
