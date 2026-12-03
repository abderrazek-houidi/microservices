-- One independent database per microservice.
CREATE DATABASE IF NOT EXISTS product_db;
CREATE DATABASE IF NOT EXISTS stock_db;
CREATE DATABASE IF NOT EXISTS fournisseur_db;
CREATE DATABASE IF NOT EXISTS facture_db;
CREATE DATABASE IF NOT EXISTS reglement_db;
CREATE DATABASE IF NOT EXISTS operateur_db;

-- The application user (created by the MYSQL_USER env var) gets access to all of them.
GRANT ALL PRIVILEGES ON product_db.* TO 'achat_user'@'%';
GRANT ALL PRIVILEGES ON stock_db.* TO 'achat_user'@'%';
GRANT ALL PRIVILEGES ON fournisseur_db.* TO 'achat_user'@'%';
GRANT ALL PRIVILEGES ON facture_db.* TO 'achat_user'@'%';
GRANT ALL PRIVILEGES ON reglement_db.* TO 'achat_user'@'%';
GRANT ALL PRIVILEGES ON operateur_db.* TO 'achat_user'@'%';
FLUSH PRIVILEGES;
