package tn.fst.achat.facture.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Invoice line. The product lives in product-service: its id, code, label and
 * unit price are copied at invoicing time (an invoice must not change if the
 * product price changes later).
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class DetailFacture {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idDetailFacture;

    private Integer qteCommandee;

    private float prixTotalDetail;

    private Integer pourcentageRemise;

    private float montantRemise;

    private Long produitId;

    private String codeProduit;

    private String libelleProduit;

    private float prixUnitaire;

    @ManyToOne
    private Facture facture;
}
