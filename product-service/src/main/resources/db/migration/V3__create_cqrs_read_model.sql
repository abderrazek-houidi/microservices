-- CQRS read model (written only by ProductProjection).
CREATE TABLE product_view (
    product_id VARCHAR(64) NOT NULL,
    code VARCHAR(255) NOT NULL,
    libelle VARCHAR(255) NOT NULL,
    prix DOUBLE NOT NULL,
    quantite INT NOT NULL,
    categorie VARCHAR(255) DEFAULT NULL,
    version BIGINT NOT NULL,
    last_updated DATETIME(6) DEFAULT NULL,
    PRIMARY KEY (product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
