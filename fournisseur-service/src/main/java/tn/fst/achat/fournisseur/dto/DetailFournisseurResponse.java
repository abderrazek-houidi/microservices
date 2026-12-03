package tn.fst.achat.fournisseur.dto;

import java.time.LocalDate;

public record DetailFournisseurResponse(
        Long idDetailFournisseur,
        String email,
        LocalDate dateDebutCollaboration,
        String adresse,
        String matricule) {
}
