package tn.fst.achat.reglement.dto;

import java.time.LocalDate;

public record ReglementResponse(
        Long idReglement,
        float montantPaye,
        float montantRestant,
        Boolean payee,
        LocalDate dateReglement,
        Long factureId) {
}
