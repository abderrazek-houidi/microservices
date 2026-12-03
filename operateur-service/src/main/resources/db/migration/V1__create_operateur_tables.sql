CREATE TABLE operateur (
    id_operateur BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(255) NOT NULL,
    prenom VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    PRIMARY KEY (id_operateur)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- facture_id references facture-service's database: no foreign key.
-- An invoice is assigned to at most one operator.
CREATE TABLE operateur_facture (
    operateur_id BIGINT NOT NULL,
    facture_id BIGINT NOT NULL,
    PRIMARY KEY (facture_id),
    KEY idx_operateur_facture_operateur (operateur_id),
    CONSTRAINT fk_operateur_facture_operateur FOREIGN KEY (operateur_id) REFERENCES operateur (id_operateur)
        ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
