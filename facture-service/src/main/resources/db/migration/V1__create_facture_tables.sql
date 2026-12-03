-- fournisseur_id and produit_id reference other services' databases: no foreign keys.
CREATE TABLE facture (
    id_facture BIGINT NOT NULL AUTO_INCREMENT,
    montant_remise FLOAT NOT NULL,
    montant_facture FLOAT NOT NULL,
    date_creation_facture DATE DEFAULT NULL,
    date_derniere_modification_facture DATE DEFAULT NULL,
    archivee BIT(1) DEFAULT NULL,
    fournisseur_id BIGINT DEFAULT NULL,
    PRIMARY KEY (id_facture),
    KEY idx_facture_fournisseur (fournisseur_id),
    KEY idx_facture_date (date_creation_facture)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE detail_facture (
    id_detail_facture BIGINT NOT NULL AUTO_INCREMENT,
    qte_commandee INT DEFAULT NULL,
    prix_total_detail FLOAT NOT NULL,
    pourcentage_remise INT DEFAULT NULL,
    montant_remise FLOAT NOT NULL,
    produit_id BIGINT DEFAULT NULL,
    code_produit VARCHAR(255) DEFAULT NULL,
    libelle_produit VARCHAR(255) DEFAULT NULL,
    prix_unitaire FLOAT NOT NULL DEFAULT 0,
    facture_id_facture BIGINT DEFAULT NULL,
    PRIMARY KEY (id_detail_facture),
    KEY idx_detail_facture_facture (facture_id_facture),
    CONSTRAINT fk_detail_facture_facture FOREIGN KEY (facture_id_facture) REFERENCES facture (id_facture)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
