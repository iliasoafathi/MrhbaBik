-- Nom anglais des monuments, envoyé à service-ia : le modèle CLIP reconnaît mieux « Hassan Tower » que « Tour Hassan ».
-- Facultatif : s'il est vide, le back-end envoie le nom français.
ALTER TABLE monument ADD COLUMN nom_anglais VARCHAR(150);

UPDATE monument m
SET nom_anglais = d.nom_anglais
FROM (VALUES
    ('KOUTOUBIA', 'Koutoubia Mosque'),
    ('PALAIS_BAHIA', 'Bahia Palace'),
    ('MEDERSA_BEN_YOUSSEF', 'Ben Youssef Madrasa'),
    ('TOMBEAUX_SAADIENS', 'Saadian Tombs'),
    ('MEDERSA_BOU_INANIA', 'Bou Inania Madrasa'),
    ('BAB_BOUJLOUD', 'Bab Boujloud Gate'),
    ('QARAOUIYINE', 'Al-Qarawiyyin Mosque'),
    ('BAB_MANSOUR', 'Bab Mansour Gate'),
    ('TOUR_HASSAN', 'Hassan Tower'),
    ('KASBAH_OUDAYAS', 'Kasbah of the Udayas'),
    ('HASSAN_II', 'Hassan II Mosque'),
    ('GROTTES_HERCULE', 'Caves of Hercules')
) AS d (code, nom_anglais)
WHERE m.code_api_vision = d.code;
