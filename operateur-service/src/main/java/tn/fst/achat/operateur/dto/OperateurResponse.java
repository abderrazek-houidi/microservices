package tn.fst.achat.operateur.dto;

import java.util.Set;

/** The password (hash) is never returned. */
public record OperateurResponse(
        Long idOperateur,
        String nom,
        String prenom,
        Set<Long> factureIds) {
}
