package tn.fst.achat.operateur.entities;

import java.util.HashSet;
import java.util.Set;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Operateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idOperateur;

    private String nom;

    private String prenom;

    /** BCrypt hash. */
    private String password;

    /** Invoices live in facture-service: only their ids are stored. */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "operateur_facture", joinColumns = @JoinColumn(name = "operateur_id"))
    @Column(name = "facture_id")
    private Set<Long> factureIds = new HashSet<>();
}
