-- facture_id references facture-service's database: no foreign key.
CREATE TABLE reglement (
    id_reglement BIGINT NOT NULL AUTO_INCREMENT,
    montant_paye FLOAT NOT NULL,
    montant_restant FLOAT NOT NULL,
    payee BIT(1) NOT NULL,
    date_reglement DATE NOT NULL,
    facture_id BIGINT NOT NULL,
    PRIMARY KEY (id_reglement),
    KEY idx_reglement_facture (facture_id),
    KEY idx_reglement_date (date_reglement)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
