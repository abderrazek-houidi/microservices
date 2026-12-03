INSERT INTO secteur_activite (code_secteur_activite, libelle_secteur_activite) VALUES
    ('SA-IT', 'Informatique'),
    ('SA-OFF', 'Fournitures de bureau'),
    ('SA-LOG', 'Logistique');

INSERT INTO detail_fournisseur (email, date_debut_collaboration, adresse, matricule) VALUES
    ('contact@techdistrib.tn', '2023-03-01', 'Rue de Marseille, Tunis', 'MF-1001'),
    ('ventes@bureauplus.tn', '2024-01-15', 'Avenue Habib Bourguiba, Sfax', 'MF-1002'),
    ('info@logistica.tn', '2025-06-10', 'Zone industrielle, Sousse', 'MF-1003');

INSERT INTO fournisseur (code, libelle, categorie_fournisseur, detail_fournisseur_id) VALUES
    ('F-001', 'TechDistrib', 'CONVENTIONNE', 1),
    ('F-002', 'Bureau Plus', 'ORDINAIRE', 2),
    ('F-003', 'Logistica', 'ORDINAIRE', 3);

INSERT INTO fournisseur_secteur_activite (fournisseur_id, secteur_activite_id) VALUES
    (1, 1), (2, 2), (3, 3), (1, 3);
