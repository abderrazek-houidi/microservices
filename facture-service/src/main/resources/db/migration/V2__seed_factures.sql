INSERT INTO facture (montant_remise, montant_facture, date_creation_facture, archivee, fournisseur_id) VALUES
    (10.0, 269.8, '2026-11-05', b'0', 1),
    (5.5, 136.5, '2026-11-20', b'0', 2),
    (0.0, 179.0, '2026-12-01', b'0', 1);

INSERT INTO detail_facture (qte_commandee, prix_total_detail, pourcentage_remise, montant_remise,
                            produit_id, code_produit, libelle_produit, prix_unitaire, facture_id_facture) VALUES
    (4, 90.0, 10, 10.0, 3, 'PROD-MOUSE', 'Wireless mouse', 25.0, 1),
    (2, 179.8, 0, 0.0, 4, 'PROD-KEYB', 'Mechanical keyboard', 89.9, 1),
    (20, 104.5, 5, 5.5, 1, 'PROD-PAPER', 'Printer paper', 5.5, 2),
    (10, 32.0, 0, 0.0, 2, 'PROD-PEN', 'Ballpoint pens (box)', 3.2, 2),
    (1, 179.0, 0, 0.0, 5, 'PROD-SCREEN', '24-inch monitor', 179.0, 3);
