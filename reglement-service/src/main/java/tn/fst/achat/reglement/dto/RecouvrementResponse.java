package tn.fst.achat.reglement.dto;

import java.time.LocalDate;

public record RecouvrementResponse(
        LocalDate startDate,
        LocalDate endDate,
        double totalFactures,
        double totalRegle,
        double pourcentageRecouvrement) {
}
