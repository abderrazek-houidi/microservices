package tn.fst.achat.reglement.clients;

import java.time.LocalDate;

public record FactureDto(
        Long idFacture,
        float montantFacture,
        LocalDate dateCreationFacture,
        Boolean archivee) {
}
