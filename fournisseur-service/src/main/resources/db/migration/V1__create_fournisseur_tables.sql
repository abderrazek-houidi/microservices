CREATE TABLE detail_fournisseur (
    id_detail_fournisseur BIGINT NOT NULL AUTO_INCREMENT,
    email VARCHAR(255) DEFAULT NULL,
    date_debut_collaboration DATE DEFAULT NULL,
    adresse VARCHAR(255) NOT NULL,
    matricule VARCHAR(255) NOT NULL,
    PRIMARY KEY (id_detail_fournisseur)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE secteur_activite (
    id_secteur_activite BIGINT NOT NULL AUTO_INCREMENT,
    code_secteur_activite VARCHAR(255) NOT NULL,
    libelle_secteur_activite VARCHAR(255) NOT NULL,
    PRIMARY KEY (id_secteur_activite)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE fournisseur (
    id_fournisseur BIGINT NOT NULL AUTO_INCREMENT,
    code VARCHAR(255) NOT NULL,
    libelle VARCHAR(255) NOT NULL,
    categorie_fournisseur ENUM ('CONVENTIONNE', 'ORDINAIRE') NOT NULL,
    detail_fournisseur_id BIGINT DEFAULT NULL,
    PRIMARY KEY (id_fournisseur),
    UNIQUE KEY uk_fournisseur_detail (detail_fournisseur_id),
    CONSTRAINT fk_fournisseur_detail FOREIGN KEY (detail_fournisseur_id)
        REFERENCES detail_fournisseur (id_detail_fournisseur)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE fournisseur_secteur_activite (
    fournisseur_id BIGINT NOT NULL,
    secteur_activite_id BIGINT NOT NULL,
    PRIMARY KEY (fournisseur_id, secteur_activite_id),
    CONSTRAINT fk_fsa_fournisseur FOREIGN KEY (fournisseur_id) REFERENCES fournisseur (id_fournisseur),
    CONSTRAINT fk_fsa_secteur FOREIGN KEY (secteur_activite_id) REFERENCES secteur_activite (id_secteur_activite)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
