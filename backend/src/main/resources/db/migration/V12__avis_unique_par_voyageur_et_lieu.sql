-- M5 : un seul avis par voyageur et par lieu (il peut le modifier ou le supprimer).
-- En cas de doublons déjà présents, la migration échoue volontairement : aucun avis n'est supprimé en silence.
ALTER TABLE avis ADD CONSTRAINT uk_avis_voyageur_lieu UNIQUE (voyageur_id, lieu_id);

-- L'index de la contrainte commence par voyageur_id : l'index simple fait double emploi.
DROP INDEX idx_avis_voyageur;

-- Avis en attente d'analyse, relus périodiquement par la tâche de réanalyse.
CREATE INDEX idx_avis_non_analyse ON avis (id) WHERE sentiment IS NULL;
