package tn.fst.achat.product.entities;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Produit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long idProduit;

    private String codeProduit;

    private String libelleProduit;

    private float prix;

    private LocalDate dateCreation;

    private LocalDate dateDerniereModification;

    /**
     * Stock lives in stock-service (another database), so only its id is stored here.
     * Details are fetched through the StockClient Feign client.
     */
    private Long stockId;

    @ManyToOne(fetch = FetchType.LAZY)
    private CategorieProduit categorieProduit;
}
