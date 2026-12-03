INSERT INTO categorie_produit (code_categorie, libelle_categorie) VALUES
    ('CAT-OFFICE', 'Office supplies'),
    ('CAT-IT', 'IT equipment');

INSERT INTO produit (code_produit, libelle_produit, prix, date_creation, stock_id, categorie_produit_id_categorie_produit) VALUES
    ('PROD-PAPER', 'Printer paper', 5.5, CURRENT_DATE, 1, 1),
    ('PROD-PEN', 'Ballpoint pens (box)', 3.2, CURRENT_DATE, 1, 1),
    ('PROD-MOUSE', 'Wireless mouse', 25.0, CURRENT_DATE, 2, 2),
    ('PROD-KEYB', 'Mechanical keyboard', 89.9, CURRENT_DATE, 3, 2),
    ('PROD-SCREEN', '24-inch monitor', 179.0, CURRENT_DATE, NULL, 2);
