CREATE TABLE stock (
    id_stock BIGINT NOT NULL AUTO_INCREMENT,
    libelle_stock VARCHAR(255) NOT NULL,
    qte INT NOT NULL,
    qte_min INT NOT NULL,
    PRIMARY KEY (id_stock)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
