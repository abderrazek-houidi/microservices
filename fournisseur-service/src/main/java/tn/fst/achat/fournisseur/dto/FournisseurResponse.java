package tn.fst.achat.fournisseur.dto;

import java.util.Set;

import tn.fst.achat.fournisseur.entities.CategorieFournisseur;

public record FournisseurResponse(
        Long idFournisseur,
        String code,
        String libelle,
        CategorieFournisseur categorieFournisseur,
        Long detailFournisseurId,
        Set<Long> secteurActiviteIds,
        DetailFournisseurResponse detail) {
}
