package tn.fst.achat.reglement.entities;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Reglement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idReglement;

    private float montantPaye;

    private float montantRestant;

    private Boolean payee;

    private LocalDate dateReglement;

    /** Invoice lives in facture-service (another database): only its id is stored. */
    private Long factureId;
}
