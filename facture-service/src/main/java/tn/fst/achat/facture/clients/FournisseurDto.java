package tn.fst.achat.facture.clients;

public record FournisseurDto(
        Long idFournisseur,
        String code,
        String libelle,
        String categorieFournisseur) {
}
