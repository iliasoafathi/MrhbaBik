-- Données de test : villes, monuments, lieux par catégorie, plats, numéros d'urgence nationaux.
-- Les clés étrangères sont résolues par le nom de la ville (aucun id codé en dur).

INSERT INTO ville (nom, region, latitude, longitude) VALUES
    ('Marrakech',  'Marrakech-Safi',              31.6295, -7.9811),
    ('Fès',        'Fès-Meknès',                  34.0331, -5.0003),
    ('Tanger',     'Tanger-Tétouan-Al Hoceïma',   35.7595, -5.8340),
    ('Meknès',     'Fès-Meknès',                  33.8935, -5.5473),
    ('Rabat',      'Rabat-Salé-Kénitra',          34.0209, -6.8416),
    ('Casablanca', 'Casablanca-Settat',           33.5731, -7.5898);

-- Monuments : une ligne dans lieu (sans catégorie) + une ligne dans monument (même id)
WITH donnees (nom, ville, adresse, lat, lon, horaires, histoire, epoque, style, code) AS (VALUES
    ('Mosquée Koutoubia', 'Marrakech', 'Avenue Mohammed V, Médina', 31.6237, -7.9936,
     'Extérieur visible en permanence ; intérieur réservé aux musulmans',
     'Plus grande mosquée de Marrakech, édifiée sous les Almohades. Son minaret de 77 m a inspiré la Giralda de Séville et la tour Hassan de Rabat.',
     'XIIe siècle (Almohades)', 'Almohade', 'KOUTOUBIA'),
    ('Palais de la Bahia', 'Marrakech', 'Rue Riad Zitoun el Jdid, Médina', 31.6217, -7.9830,
     'Tous les jours 9h-17h',
     'Palais construit pour le grand vizir Si Moussa puis agrandi par son fils Ba Ahmed. Jardins, cours et salons décorés de zellige et de cèdre peint.',
     'Fin du XIXe siècle (Alaouites)', 'Arabo-andalou', 'PALAIS_BAHIA'),
    ('Médersa Ben Youssef', 'Marrakech', 'Place Ben Youssef, Médina', 31.6320, -7.9862,
     'Tous les jours 9h-18h',
     'Ancienne école coranique, l''une des plus grandes du Maghreb, rebâtie par les Saadiens. Patio central avec bassin et décor de stuc et de cèdre sculpté.',
     'XVIe siècle (Saadiens)', 'Saadien', 'MEDERSA_BEN_YOUSSEF'),
    ('Tombeaux saadiens', 'Marrakech', 'Rue de la Kasbah, Médina', 31.6173, -7.9886,
     'Tous les jours 9h-17h',
     'Nécropole de la dynastie saadienne, murée sous Moulay Ismaïl et redécouverte en 1917. Salle des douze colonnes en marbre de Carrare.',
     'XVIe siècle (Saadiens)', 'Saadien', 'TOMBEAUX_SAADIENS'),
    ('Médersa Bou Inania', 'Fès', 'Talaa Kebira, Fès el-Bali', 34.0618, -4.9830,
     'Tous les jours 9h-18h, fermée pendant la prière',
     'Médersa fondée par le sultan mérinide Abou Inan Faris, à la fois école et mosquée. Horloge hydraulique en façade.',
     'XIVe siècle (Mérinides)', 'Mérinide', 'MEDERSA_BOU_INANIA'),
    ('Bab Boujloud', 'Fès', 'Place Boujloud, Fès el-Bali', 34.0617, -4.9837,
     'Accès libre',
     'Porte monumentale qui marque l''entrée principale de la médina de Fès el-Bali, ornée de zellige bleu côté extérieur et vert côté intérieur.',
     '1913', 'Mauresque', 'BAB_BOUJLOUD'),
    ('Mosquée Al Quaraouiyine', 'Fès', 'Derb Boutouil, Fès el-Bali', 34.0647, -4.9733,
     'Intérieur réservé aux musulmans ; vue depuis les portes',
     'Fondée par Fatima al-Fihriya, elle abrite l''une des plus anciennes universités encore en activité au monde.',
     '859 (Idrissides), agrandie aux Almoravides', 'Almoravide', 'QARAOUIYINE'),
    ('Bab Mansour', 'Meknès', 'Place El Hedim', 33.8932, -5.5664,
     'Accès libre',
     'Porte monumentale de la ville impériale de Moulay Ismaïl, achevée sous son fils Moulay Abdallah. Décor de zellige et colonnes de marbre.',
     'XVIIIe siècle (Alaouites)', 'Alaouite', 'BAB_MANSOUR'),
    ('Tour Hassan', 'Rabat', 'Boulevard Mohamed Lyazidi', 34.0240, -6.8227,
     'Tous les jours 8h-18h',
     'Minaret inachevé de la mosquée voulue par le calife almohade Yacoub al-Mansour, entouré de ses colonnes et voisin du mausolée Mohammed V.',
     'Fin du XIIe siècle (Almohades)', 'Almohade', 'TOUR_HASSAN'),
    ('Kasbah des Oudayas', 'Rabat', 'Embouchure du Bouregreg', 34.0316, -6.8361,
     'Accès libre',
     'Forteresse almohade dominant l''embouchure du Bouregreg, aux ruelles blanches et bleues et à la porte monumentale Bab Oudaya.',
     'XIIe siècle (Almohades)', 'Almohade', 'KASBAH_OUDAYAS'),
    ('Mosquée Hassan II', 'Casablanca', 'Boulevard de la Corniche', 33.6083, -7.6328,
     'Visites guidées tous les jours hors heures de prière',
     'Construite en partie sur la mer, elle possède l''un des plus hauts minarets du monde (210 m). Ouverte aux non-musulmans lors des visites guidées.',
     '1993', 'Néo-mauresque', 'HASSAN_II'),
    ('Grottes d''Hercule', 'Tanger', 'Cap Spartel', 35.7597, -5.9394,
     'Tous les jours 9h-19h',
     'Grottes en partie naturelles au cap Spartel ; l''ouverture sur l''océan évoque la carte de l''Afrique. Liées à la légende d''Hercule.',
     'Site préhistorique', NULL, 'GROTTES_HERCULE')
),
ins AS (
    INSERT INTO lieu (nom, adresse, latitude, longitude, horaires, ville_id)
    SELECT d.nom, d.adresse, d.lat, d.lon, d.horaires, v.id
    FROM donnees d JOIN ville v ON v.nom = d.ville
    RETURNING id, nom
)
INSERT INTO monument (id, histoire, epoque, style_architectural, code_api_vision)
SELECT ins.id, d.histoire, d.epoque, d.style, d.code
FROM ins JOIN donnees d ON d.nom = ins.nom;

-- Lieux par catégorie
INSERT INTO lieu (nom, categorie, adresse, latitude, longitude, horaires, ville_id)
SELECT d.nom, d.categorie, d.adresse, d.lat, d.lon, d.horaires, v.id
FROM (VALUES
    ('Mosquée Ben Youssef',          'MOSQUEE',    'Place Ben Youssef, Médina',          'Marrakech',  31.6313, -7.9867, 'Réservée aux musulmans'),
    ('Zaouïa Moulay Idriss II',      'MOSQUEE',    'Derb Moulay Idriss, Fès el-Bali',    'Fès',        34.0640, -4.9757, 'Réservée aux musulmans'),
    ('Musée Mohammed VI d''art moderne et contemporain', 'MUSEE', 'Avenue Moulay Hassan', 'Rabat', 34.0153, -6.8378, 'Mer-lun 10h-18h'),
    ('Musée Dar Batha',              'MUSEE',      'Place de l''Istiqlal, Batha',        'Fès',        34.0613, -4.9858, 'Mer-lun 9h-17h'),
    ('Jardin Majorelle',             'JARDIN',     'Rue Yves Saint Laurent',             'Marrakech',  31.6417, -8.0033, 'Tous les jours 8h-18h'),
    ('Jardins andalous des Oudayas', 'JARDIN',     'Kasbah des Oudayas',                 'Rabat',      34.0310, -6.8360, 'Tous les jours 9h-18h'),
    ('Café Hafa',                    'CAFE',       'Avenue Hadi Mohamed Tazi, Marshan',  'Tanger',     35.7877, -5.8233, 'Tous les jours 9h-23h'),
    ('Café des Épices',              'CAFE',       'Place Rahba Kedima, Médina',         'Marrakech',  31.6293, -7.9869, 'Tous les jours 9h-22h'),
    ('Rick''s Café',                 'RESTAURANT', 'Boulevard Sour Jdid, Ancienne médina', 'Casablanca', 33.6059, -7.6199, 'Tous les jours 12h-15h et 18h30-1h'),
    ('La Sqala',                     'RESTAURANT', 'Boulevard des Almohades',            'Casablanca', 33.6034, -7.6206, 'Tous les jours 8h-23h'),
    ('La Mamounia',                  'HOTEL',      'Avenue Bab Jdid',                    'Marrakech',  31.6214, -8.0025, 'Réception 24h/24'),
    ('Hôtel El Minzah',              'HOTEL',      '85 rue de la Liberté',               'Tanger',     35.7820, -5.8133, 'Réception 24h/24')
) AS d (nom, categorie, adresse, ville, lat, lon, horaires)
JOIN ville v ON v.nom = d.ville;

-- Plats par ville (image_url laissée vide : pas d'URL inventée)
INSERT INTO plat (nom, description, ville_id)
SELECT d.nom, d.description, v.id
FROM (VALUES
    ('Tanjia marrakchia',       'Viande de bœuf ou d''agneau confite au cumin, safran et smen, cuite lentement dans une jarre.', 'Marrakech'),
    ('Méchoui',                 'Agneau entier rôti lentement, servi avec du sel et du cumin.', 'Marrakech'),
    ('Pastilla au pigeon',      'Feuilleté sucré-salé au pigeon, amandes, cannelle et sucre glace.', 'Fès'),
    ('Harira',                  'Soupe de tomates, lentilles et pois chiches, servie notamment pendant le ramadan.', 'Fès'),
    ('Bissara',                 'Purée de fèves sèches à l''huile d''olive et au cumin, servie chaude.', 'Tanger'),
    ('Calentica',               'Flan salé de farine de pois chiches cuit au four, vendu dans la rue.', 'Tanger'),
    ('Khlii',                   'Viande de bœuf séchée et confite dans sa graisse, servie avec des œufs.', 'Meknès'),
    ('Tajine aux pruneaux',     'Agneau mijoté aux pruneaux, amandes grillées et sésame.', 'Meknès'),
    ('Seffa',                   'Vermicelles ou couscous cuits à la vapeur, sucrés à la cannelle et aux amandes.', 'Rabat'),
    ('Couscous aux sept légumes', 'Couscous traditionnel du vendredi, servi avec viande et légumes de saison.', 'Rabat'),
    ('Tajine de poisson à la chermoula', 'Poisson mariné à la coriandre, ail, cumin et citron, mijoté avec légumes.', 'Casablanca'),
    ('Sardines farcies',        'Sardines garnies de chermoula puis frites ou grillées.', 'Casablanca')
) AS d (nom, description, ville)
JOIN ville v ON v.nom = d.ville;

-- Numéros d'urgence nationaux (ville_id NULL)
INSERT INTO numero_urgence (service, numero) VALUES
    ('Police', '19'),
    ('Gendarmerie royale', '177'),
    ('Pompiers et ambulances (Protection civile)', '15'),
    ('SAMU', '141');
