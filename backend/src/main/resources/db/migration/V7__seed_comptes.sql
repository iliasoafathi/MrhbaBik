-- Comptes de test, POUR LE DÉVELOPPEMENT UNIQUEMENT.
--   admin@tourisme.ma    / Admin123!     (Administrateur)
--   voyageur@tourisme.ma / Voyageur123!  (Voyageur)
-- Hachés générés avec BCryptPasswordEncoder (coût 10).

WITH u AS (
    INSERT INTO utilisateur (nom, prenom, email, mot_de_passe_hash, date_inscription)
    VALUES ('Admin', 'Plateforme', 'admin@tourisme.ma',
            '$2a$10$9i4IMe7l3z0sPGAwOb4tXeDaC1bGDugnnKXo/L0rDNcbsmbB/YSEi', now())
    RETURNING id
)
INSERT INTO administrateur (id, niveau_acces) SELECT id, 1 FROM u;

WITH u AS (
    INSERT INTO utilisateur (nom, prenom, email, mot_de_passe_hash, date_inscription)
    VALUES ('Martin', 'Claire', 'voyageur@tourisme.ma',
            '$2a$10$R/NfGeNRxsmnYFi5jS92a.JToBgX9Na2IFxolf3xKksXbSqTv7Qje', now())
    RETURNING id
)
INSERT INTO voyageur (id, langue, devise_preferee) SELECT id, 'fr', 'EUR' FROM u;
