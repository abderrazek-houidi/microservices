CREATE TABLE categorie_produit (
    id_categorie_produit BIGINT NOT NULL AUTO_INCREMENT,
    code_categorie VARCHAR(255) NOT NULL,
    libelle_categorie VARCHAR(255) NOT NULL,
    PRIMARY KEY (id_categorie_produit)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- stock_id references a stock in stock-service (another database): no foreign key.
CREATE TABLE produit (
    id_produit BIGINT NOT NULL AUTO_INCREMENT,
    code_produit VARCHAR(255) NOT NULL,
    libelle_produit VARCHAR(255) NOT NULL,
    prix FLOAT NOT NULL,
    date_creation DATE DEFAULT NULL,
    date_derniere_modification DATE DEFAULT NULL,
    stock_id BIGINT DEFAULT NULL,
    categorie_produit_id_categorie_produit BIGINT DEFAULT NULL,
    PRIMARY KEY (id_produit),
    KEY idx_produit_categorie (categorie_produit_id_categorie_produit),
    KEY idx_produit_stock (stock_id),
    CONSTRAINT fk_produit_categorie FOREIGN KEY (categorie_produit_id_categorie_produit)
        REFERENCES categorie_produit (id_categorie_produit)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
