package tn.fst.achat.operateur.clients;

import java.time.LocalDate;

public record FactureDto(
        Long idFacture,
        float montantFacture,
        LocalDate dateCreationFacture,
        Boolean archivee) {
}
