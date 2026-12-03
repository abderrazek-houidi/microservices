package tn.fst.achat.fournisseur.dto;

import jakarta.validation.constraints.NotBlank;

public record SecteurActiviteRequest(
        @NotBlank String codeSecteurActivite,
        @NotBlank String libelleSecteurActivite) {
}
