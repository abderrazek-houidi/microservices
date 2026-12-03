package tn.fst.achat.product.cqrs.queries;

import java.time.Instant;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Read model (MySQL table product_view), kept up to date by ProductProjection. */
@Entity
@Table(name = "product_view")
@Getter
@Setter
@NoArgsConstructor
public class ProductView {

    @Id
    private String productId;

    private String code;

    private String libelle;

    private double prix;

    private int quantite;

    private String categorie;

    private long version;

    private Instant lastUpdated;
}
