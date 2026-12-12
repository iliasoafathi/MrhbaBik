-- Lieux réels pour le moteur d'itinéraire (M2) : 6 à 10 lieux connus par ville.
--
-- Source : OpenStreetMap, © OpenStreetMap contributors, données sous licence ODbL
-- (https://www.openstreetmap.org/copyright). Import ponctuel via l'API Overpass le 12 décembre 2026,
-- une requête par ville (rayon de 2,5 à 4 km autour du centre ; Casablanca et Essaouira via
-- une requête allégée, limitée aux établissements avec site web), jamais à l'exécution.
-- Nom, catégorie, adresse, coordonnées et horaires (syntaxe opening_hours d'OSM) sont repris tels quels ;
-- aucune coordonnée n'est inventée. L'identifiant OSM de chaque lieu figure en commentaire.
-- Sélection : jardins, musées, cafés, restaurants et hôtels les mieux renseignés (fiche Wikidata ou
-- Wikipédia, site web, horaires, adresse), hors restauration rapide et hors doublons des lieux de V6.
-- Les mosquées ne sont pas importées : OSM n'indique pas si elles se visitent (souvent réservées aux musulmans).

INSERT INTO lieu (nom, categorie, adresse, latitude, longitude, horaires, ville_id)
SELECT d.nom, d.categorie, d.adresse, d.lat, d.lon, d.horaires, v.id
FROM (VALUES
    -- Marrakech
    ('Jardin de l''Agdal', 'JARDIN', NULL, 'Marrakech', 31.5987152, -7.9766943, NULL),  -- osm way/25487476
    ('Musée de la Musique', 'MUSEE', '5 Derb Hammam', 'Marrakech', 31.6293595, -7.9887794, 'Mo-Su 10:00-19:00'),  -- osm node/4595271890
    ('Musée Dar El Bacha', 'MUSEE', NULL, 'Marrakech', 31.6313866, -7.9923528, 'Tu-Su 10:00-18:00'),  -- osm node/5744334021
    ('Le Cantine Des Gazelles', 'CAFE', NULL, 'Marrakech', 31.6259263, -7.9862026, NULL),  -- osm node/4841221621
    ('Kartell Kollektiv', 'CAFE', '14 Rue halab', 'Marrakech', 31.6363854, -8.0095791, 'Mo-Th, Sa 09:00-19:00; Fr 15:00-19:00'),  -- osm node/9944943717
    ('Zwin Zwin café', 'RESTAURANT', '10 Rue El Moustachfa', 'Marrakech', 31.6219848, -7.9884598, 'Mo-Su 08:00-22:00'),  -- osm node/660578084
    ('La Villa des Orangers', 'RESTAURANT', '6 Rue Sidi Mimoun', 'Marrakech', 31.6203219, -7.9917418, '19:30+'),  -- osm node/3215150598
    ('Hotel Riu Tikida Garden', 'HOTEL', 'Route des Jardins de la Palmeraie', 'Marrakech', 31.6510884, -7.9791462, '24/7'),  -- osm way/1436469806
    ('Kasbah Red Castle', 'HOTEL', '3 Derb Riad', 'Marrakech', 31.6157301, -7.9866247, NULL),  -- osm node/13416205651
    -- Fès
    ('Parc de Jnan Sbil', 'JARDIN', NULL, 'Fès', 34.0585551, -4.9878437, 'Tu-Su 09:00-20:00'),  -- osm way/95233178
    ('Al Oud', 'RESTAURANT', '221 Rue Talaâ Kbira الطالعة الكبيرة', 'Fès', 34.0633692, -4.9817541, 'Mo-Su,PH 10:00-22:00'),  -- osm node/7099704986
    ('Fondouk Bazaar', 'RESTAURANT', NULL, 'Fès', 34.0643529, -4.9795588, 'Mo-Su 12:00-21:45'),  -- osm node/10693893605
    ('Riad Fes Ziyat', 'HOTEL', '17 derb sornas', 'Fès', 34.0579993, -4.9782444, 'Mo-Su 07:30-22:00'),  -- osm node/13544192201
    ('Riad Les Oudayas', 'RESTAURANT', '5 et 6 Rue el-Hamia', 'Fès', 34.059842, -4.9781765, '07:00-23:00'),  -- osm node/4550024469
    ('The Ruined Garden', 'RESTAURANT', '15 Derb Idrissi', 'Fès', 34.0620951, -4.9774646, 'Mo-Su 13:00-21:30'),  -- osm node/4821411021
    -- Tanger
    ('Tangier American Legation Institute', 'MUSEE', '8 Rue Amerique', 'Tanger', 35.7838627, -5.8108843, 'Mo-Fr 10:00-17:00, Sa-Su 10:00-15:00'),  -- osm node/2328215993
    ('Number-One', 'RESTAURANT', '1 Boulevard Mohamed V', 'Tanger', 35.7796663, -5.808379, NULL),  -- osm node/4023849067
    ('Romeo', 'RESTAURANT', 'Rue Abou Ali El Mâari', 'Tanger', 35.7781914, -5.8042879, NULL),  -- osm node/4204506392
    ('Marina Bay', 'HOTEL', '152 Avenue Mohammed VI شارع محمد السادس', 'Tanger', 35.7809993, -5.8063425, '24/7'),  -- osm node/4375708896
    ('Restaurant Bachir', 'RESTAURANT', 'Rue Zeriabe', 'Tanger', 35.7794197, -5.810983, NULL),  -- osm node/4541041689
    ('Sarayah food', 'RESTAURANT', '2 Avenue Moussa Bnou Noussair', 'Tanger', 35.7782187, -5.8098772, 'Mo-Su 14:00-00:00'),  -- osm node/5765992453
    -- Meknès
    ('Mausolée de Moulay Ismaïl', 'MUSEE', NULL, 'Meknès', 33.8910585, -5.5627076, NULL),  -- osm node/622292186
    ('Restaurant Baraka', 'RESTAURANT', '5 rue My Abdellah ben Ahmed', 'Meknès', 33.8959864, -5.5652083, 'Mo-Su 10:00-23:00'),  -- osm node/6270467186
    ('DADA MICHWAT', 'RESTAURANT', 'Avenue Mohammed V شارع محمد الخامس', 'Meknès', 33.9002563, -5.5467551, NULL),  -- osm node/8158087917
    ('Riad Yamcha', 'HOTEL', '2 Db Zenkat Nouar', 'Meknès', 33.895925, -5.5681949, '24/7'),  -- osm node/10912836205
    ('Belle Vue', 'HOTEL', '21 Boulevard des F.A.R شارع الجيش الملكي', 'Meknès', 33.8951509, -5.5488273, NULL),  -- osm way/445374315
    ('Dar lalla khadra', 'RESTAURANT', '14 Rue Sidi Ahmed Ben Khadra', 'Meknès', 33.8991181, -5.5658562, NULL),  -- osm node/12405232901
    -- Rabat
    ('Jardin Nouzhat Hassan', 'JARDIN', NULL, 'Rabat', 34.0219042, -6.8341079, NULL),  -- osm way/35032391
    ('Musée d''Histoire et des Civilisations', 'MUSEE', 'Rue Moulay Abdalaziz زنقة مولاي عبد العزيز', 'Rabat', 34.0137649, -6.8315885, 'We-Mo 10:00-18:00'),  -- osm way/42354863
    ('Mausolée Mohammed V', 'MUSEE', NULL, 'Rabat', 34.0225258, -6.821335, 'Mo-Th 08:00-18:00; Fr 08:00-13:20, 14:25-18:00; Sa-Su 08:15-17:45'),  -- osm node/13374374557
    ('Restaurant de la Liberation', 'RESTAURANT', '256 Avenue Mohamed V شارع محمد الخامس', 'Rabat', 34.0235955, -6.8388874, NULL),  -- osm node/5691011722
    ('Restaurant Gardenia', 'RESTAURANT', '23 Avenue Atlas شارع الأطلس', 'Rabat', 33.9962299, -6.8474284, 'Mo-Su 09:00-21:00'),  -- osm node/8401946794
    ('Hôtel Rihab', 'HOTEL', '45 Avenue Moulay Ismail شارع مولاي اسماعيل', 'Rabat', 34.0206863, -6.8271917, '24/7'),  -- osm node/2585574489
    ('Le Pietri', 'HOTEL', '4 Rue Tobrouk زنقة طبرق', 'Rabat', 34.0162377, -6.8322101, NULL),  -- osm node/2122738367
    -- Casablanca
    ('Murdoch Park', 'JARDIN', NULL, 'Casablanca', 33.5794202, -7.6131727, NULL),  -- osm way/85497352
    ('Parc de la Ligue Arabe', 'JARDIN', NULL, 'Casablanca', 33.5882716, -7.624064, NULL),  -- osm way/572383035
    ('Meson Asador', 'RESTAURANT', 'Rue Al Woroud', 'Casablanca', 33.5847519, -7.6210168, 'Mo-Su 12:00-24:00'),  -- osm node/5636207803
    ('Hyatt Regency Casablanca', 'HOTEL', 'Place des Nations Unies ساحة الأمم المتحدة', 'Casablanca', 33.596087, -7.6188275, '24/7'),  -- osm node/13920019374
    ('DoubleTree by Hilton Casablanca City Centre', 'HOTEL', 'Avenue Pasteur شارع باستور', 'Casablanca', 33.59572, -7.6001371, NULL),  -- osm node/10916037305
    ('Oum Palace', 'HOTEL', '12 Rue Kamal Mohamed', 'Casablanca', 33.596253, -7.6143281, NULL),  -- osm node/3214359705
    -- Essaouira
    ('Mandala Society', 'CAFE', 'Avenue de L''Istiqlal', 'Essaouira', 31.5134601, -9.7690345, 'Mo-Su 09:30-22:30'),  -- osm node/6414108788
    ('Le Sirocco', 'RESTAURANT', 'Rue Ibn Choud', 'Essaouira', 31.5134623, -9.7720267, 'Mo-Su 12:00-15:00, 19:00-23:00'),  -- osm node/3370584424
    ('Le Fondouk By Dar l''Oussia', 'RESTAURANT', '4 Mohamed Ben Massoud', 'Essaouira', 31.5112997, -9.7703138, NULL),  -- osm node/13063350401
    ('La Coupole', 'RESTAURANT', '50 Ave. Mohammd V', 'Essaouira', 31.5051299, -9.7635581, NULL),  -- osm node/10285828946
    ('Riad Zahra Essaouira', 'HOTEL', 'Amira Lalla Meriem', 'Essaouira', 31.4991498, -9.761717, NULL),  -- osm node/1640286845
    ('Riad Zawia', 'HOTEL', '28 Rue Touahen', 'Essaouira', 31.515424, -9.7705869, NULL)   -- osm node/10107147603
) AS d (nom, categorie, adresse, ville, lat, lon, horaires)
JOIN ville v ON v.nom = d.ville;
