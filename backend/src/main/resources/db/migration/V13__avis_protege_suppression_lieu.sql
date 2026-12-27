-- Administration (EF-31, EF-32) : supprimer un lieu ne doit jamais supprimer ses avis.
-- La base refuse désormais la suppression d'un lieu qui a des avis.
ALTER TABLE avis DROP CONSTRAINT fk_avis_lieu;
ALTER TABLE avis ADD CONSTRAINT fk_avis_lieu FOREIGN KEY (lieu_id) REFERENCES lieu (id) ON DELETE RESTRICT;
