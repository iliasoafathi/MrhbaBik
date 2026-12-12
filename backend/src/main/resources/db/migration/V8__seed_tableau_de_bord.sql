-- Données du tableau de bord (M1) : partenaires, services voyageurs, événements culturels.
-- Les clés étrangères sont résolues par nom (aucun id codé en dur).

-- Essaouira, nécessaire au festival Gnaoua
INSERT INTO ville (nom, region, latitude, longitude) VALUES
    ('Essaouira', 'Marrakech-Safi', 31.5085, -9.7595);

-- Partenaires : simples liens de redirection, aucun appel d'API
INSERT INTO partenaire (nom, site_web) VALUES
    ('KKday',       'https://www.kkday.com'),
    ('KiwiTaxi',    'https://kiwitaxi.com'),
    ('GetTransfer', 'https://gettransfer.com'),
    ('Airalo',      'https://www.airalo.com'),
    ('SafetyWing',  'https://safetywing.com'),
    ('DiscoverCars', 'https://www.discovercars.com');

-- Services voyageurs (EF-09)
INSERT INTO service_voyageur (nom, type, lien_externe, partenaire_id)
SELECT d.nom, d.type, d.lien, p.id
FROM (VALUES
    ('Transfert aéroport privé',      'TRANSPORT', 'https://kiwitaxi.com',              'KiwiTaxi'),
    ('Chauffeur et transfert à la demande', 'TRANSPORT', 'https://gettransfer.com',     'GetTransfer'),
    ('eSIM Maroc (données mobiles)',  'ESIM',      'https://www.airalo.com',            'Airalo'),
    ('Assurance voyage',              'ASSURANCE', 'https://safetywing.com',            'SafetyWing'),
    ('Location de voiture',           'LOCATION',  'https://www.discovercars.com',      'DiscoverCars')
) AS d (nom, type, lien, partenaire)
JOIN partenaire p ON p.nom = d.partenaire;

-- Événements culturels (EF-11)
-- DONNÉES DE DÉMONSTRATION : les festivals sont réels, mais les dates NE SONT PAS les dates réelles
-- des festivals. Elles sont calculées par rapport à la date d'application de la migration
-- (CURRENT_DATE + intervalle), réparties sur les 2 à 3 mois suivants, pour que le tableau de bord
-- affiche toujours des événements à venir juste après l'installation.
INSERT INTO evenement_culturel (titre, description, date_debut, date_fin, ville_id)
SELECT d.titre, d.description,
       (CURRENT_DATE + d.debut)::date,
       (CURRENT_DATE + d.debut + d.duree)::date,
       v.id
FROM (VALUES
    ('Festival international du film de Marrakech',
     'Rendez-vous majeur du cinéma : projections en compétition, hommages et séances gratuites en plein air sur la place Jemaa el-Fna.',
     INTERVAL '10 days', INTERVAL '8 days', 'Marrakech'),
    ('Tanjazz – Festival de jazz de Tanger',
     'Concerts de jazz d''artistes marocains et internationaux dans plusieurs scènes de la ville, entre la médina et le palais des Institutions italiennes.',
     INTERVAL '25 days', INTERVAL '4 days', 'Tanger'),
    ('Festival de Fès des musiques sacrées du monde',
     'Musiques spirituelles du monde entier dans les lieux historiques de Fès, dont Bab Al Makina et le jardin Jnan Sbil.',
     INTERVAL '45 days', INTERVAL '8 days', 'Fès'),
    ('Festival Gnaoua et musiques du monde',
     'Les maâlems gnaoua rencontrent des musiciens du monde entier sur les scènes ouvertes de la médina et de la plage d''Essaouira.',
     INTERVAL '60 days', INTERVAL '3 days', 'Essaouira'),
    ('Mawazine – Rythmes du monde',
     'Grand festival de musiques actuelles et du monde, avec des scènes gratuites réparties dans Rabat et Salé.',
     INTERVAL '80 days', INTERVAL '8 days', 'Rabat')
) AS d (titre, description, debut, duree, ville)
JOIN ville v ON v.nom = d.ville;
