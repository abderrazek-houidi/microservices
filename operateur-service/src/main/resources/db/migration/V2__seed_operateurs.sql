-- Sample password for both operators: operateur123 (stored as a BCrypt hash).
INSERT INTO operateur (nom, prenom, password) VALUES
    ('Ben Salah', 'Ali', '$2a$10$MX.jXEvgfrE5Bs1ubteVc./PlF6HyZRC6VakTGJ80hqZGgNeopiLa'),
    ('Trabelsi', 'Sarra', '$2a$10$MX.jXEvgfrE5Bs1ubteVc./PlF6HyZRC6VakTGJ80hqZGgNeopiLa');

INSERT INTO operateur_facture (operateur_id, facture_id) VALUES
    (1, 1), (1, 2), (2, 3);
