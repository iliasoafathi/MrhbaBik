-- Module M3 Exploration (EF-20 à EF-24) : index de proximité, horaires normalisés, activités de démonstration.

-- 1. Index GiST sur la géographie : ST_DWithin(geom::geography, ...) en mètres utilise cet index
--    (l'index idx_lieu_geom de V3 porte sur le type geometry et ne sert pas à une requête en geography).
CREATE INDEX idx_lieu_geog ON lieu USING GIST ((geom::geography));

-- 2. Horaires de V6 réécrits dans la syntaxe opening_hours d'OSM (celle de V9), sans rien inventer ni compléter.
--    Valeur ambiguë (fermetures aux heures de prière, sans heures précises) : NULL, statut « inconnu ».
--    Les mentions « réservé(e) aux musulmans » ne sont pas des horaires mais une règle d'accès :
--    elles restent telles quelles (le planning en déduit une visite de l'extérieur, M3 un badge dédié).
UPDATE lieu l SET horaires = d.nouveau
FROM (VALUES
    ('Palais de la Bahia',            'Tous les jours 9h-17h',  'Mo-Su 09:00-17:00'),
    ('Médersa Ben Youssef',           'Tous les jours 9h-18h',  'Mo-Su 09:00-18:00'),
    ('Tombeaux saadiens',             'Tous les jours 9h-17h',  'Mo-Su 09:00-17:00'),
    ('Médersa Bou Inania',            'Tous les jours 9h-18h, fermée pendant la prière', NULL),
    ('Bab Boujloud',                  'Accès libre',            '24/7'),
    ('Bab Mansour',                   'Accès libre',            '24/7'),
    ('Kasbah des Oudayas',            'Accès libre',            '24/7'),
    ('Tour Hassan',                   'Tous les jours 8h-18h',  'Mo-Su 08:00-18:00'),
    ('Mosquée Hassan II',             'Visites guidées tous les jours hors heures de prière', NULL),
    ('Grottes d''Hercule',            'Tous les jours 9h-19h',  'Mo-Su 09:00-19:00'),
    ('Musée Mohammed VI d''art moderne et contemporain', 'Mer-lun 10h-18h', 'We-Mo 10:00-18:00'),
    ('Musée Dar Batha',               'Mer-lun 9h-17h',         'We-Mo 09:00-17:00'),
    ('Jardin Majorelle',              'Tous les jours 8h-18h',  'Mo-Su 08:00-18:00'),
    ('Jardins andalous des Oudayas',  'Tous les jours 9h-18h',  'Mo-Su 09:00-18:00'),
    ('Café Hafa',                     'Tous les jours 9h-23h',  'Mo-Su 09:00-23:00'),
    ('Café des Épices',               'Tous les jours 9h-22h',  'Mo-Su 09:00-22:00'),
    ('Rick''s Café',                  'Tous les jours 12h-15h et 18h30-1h', 'Mo-Su 12:00-15:00, 18:30-01:00'),
    ('La Sqala',                      'Tous les jours 8h-23h',  'Mo-Su 08:00-23:00'),
    ('La Mamounia',                   'Réception 24h/24',       '24/7'),
    ('Hôtel El Minzah',               'Réception 24h/24',       '24/7')
) AS d (nom, ancien, nouveau)
WHERE l.nom = d.nom AND l.horaires = d.ancien;

-- 3. Catalogue d'activités (EF-22, EF-23).
--    DONNÉES DE DÉMONSTRATION : les activités sont plausibles mais ne correspondent pas à des offres réelles
--    des partenaires ; les prix sont indicatifs (en MAD) et le lien mène à la page d'accueil du partenaire.
INSERT INTO activite (titre, type, description, prix, devise, lien_reservation, ville_id, partenaire_id)
SELECT d.titre, d.type, d.description, d.prix, 'MAD', p.site_web, v.id, p.id
FROM (VALUES
    ('Visite guidée de la médina de Marrakech', 'VISITE_GUIDEE',
     'Souks, médersa Ben Youssef et palais de la Bahia avec un guide officiel, en petit groupe (3 h).',
     350, 'Marrakech', 'KKday'),
    ('Billet d''entrée au jardin Majorelle', 'BILLET_MUSEE',
     'Accès au jardin Majorelle ; le musée berbère se visite avec un billet combiné.',
     170, 'Marrakech', 'KKday'),
    ('Vol en montgolfière au lever du soleil', 'LOISIR',
     'Survol de la palmeraie et des villages berbères, petit-déjeuner traditionnel au retour.',
     2200, 'Marrakech', 'KKday'),
    ('Transfert aéroport Marrakech-Ménara – médina', 'TRANSFERT_TAXI',
     'Chauffeur privé de l''aéroport jusqu''à l''entrée de la médina la plus proche du riad.',
     200, 'Marrakech', 'KiwiTaxi'),
    ('Visite guidée de Fès el-Bali', 'VISITE_GUIDEE',
     'Médersa Bou Inania, tanneries Chouara et souks de la plus ancienne médina du Maroc (4 h).',
     300, 'Fès', 'KKday'),
    ('Atelier de zellige à Fès', 'LOISIR',
     'Initiation à la taille et à l''assemblage de la mosaïque de faïence avec un maâlem (2 h).',
     400, 'Fès', 'KKday'),
    ('Transfert aéroport Fès-Saïss – médina', 'TRANSFERT_TAXI',
     'Prise en charge à l''arrivée et dépôt à Bab Boujloud.',
     180, 'Fès', 'GetTransfer'),
    ('Visite guidée de la ville impériale de Meknès', 'VISITE_GUIDEE',
     'Bab Mansour, greniers de Moulay Ismaïl et place El Hedim (3 h).',
     250, 'Meknès', 'KKday'),
    ('Billet pour la mosquée Hassan II', 'BILLET_MUSEE',
     'Visite guidée de l''intérieur de la mosquée, ouverte aux non-musulmans.',
     140, 'Casablanca', 'KKday'),
    ('Transfert aéroport Mohammed V – Casablanca centre', 'TRANSFERT_TAXI',
     'Chauffeur privé de l''aéroport jusqu''à l''hôtel, dans le centre de Casablanca.',
     300, 'Casablanca', 'KiwiTaxi'),
    ('Visite guidée de Rabat impériale', 'VISITE_GUIDEE',
     'Tour Hassan, mausolée Mohammed V et kasbah des Oudayas (3 h).',
     280, 'Rabat', 'KKday'),
    ('Billet pour le musée Mohammed VI d''art moderne', 'BILLET_MUSEE',
     'Accès aux collections permanentes et aux expositions temporaires.',
     70, 'Rabat', 'KKday'),
    ('Excursion au cap Spartel et aux grottes d''Hercule', 'LOISIR',
     'Route de la corniche, phare du cap Spartel et grottes d''Hercule (demi-journée).',
     320, 'Tanger', 'KKday'),
    ('Transfert port de Tanger Med – Tanger ville', 'TRANSFERT_TAXI',
     'Chauffeur privé du port de Tanger Med jusqu''au centre-ville.',
     450, 'Tanger', 'GetTransfer'),
    ('Cours de surf à Essaouira', 'LOISIR',
     'Cours de 2 h avec moniteur, planche et combinaison fournies.',
     350, 'Essaouira', 'KKday')
) AS d (titre, type, description, prix, ville, partenaire)
JOIN ville v ON v.nom = d.ville
JOIN partenaire p ON p.nom = d.partenaire;
