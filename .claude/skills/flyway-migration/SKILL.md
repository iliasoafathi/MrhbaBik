---
name: flyway-migration
description: Écrire une migration de base de données Flyway (création ou modification de table, index PostGIS, données de test). À utiliser dès qu'une entité est créée ou modifiée, ou pour charger des données initiales.
---

# Migrations Flyway

## Emplacement et nommage

- `backend/src/main/resources/db/migration/`
- Schéma : `V{n}__{description}.sql` (ex. `V3__create_voyage.sql`), n croissant, **jamais modifier une migration
  déjà appliquée** : en créer une nouvelle.
- Données de test : `V{n}__seed_{sujet}.sql` (ex. `V20__seed_monuments_marrakech.sql`).

## Règles

- `spring.jpa.hibernate.ddl-auto=validate` : Hibernate vérifie, Flyway crée. Le SQL doit correspondre aux entités.
- Première migration : `CREATE EXTENSION IF NOT EXISTS postgis;`
- Noms SQL en snake_case (`jour_itineraire`, `budget_global`). Clés étrangères nommées `fk_<table>_<cible>`.
- Énumérations stockées en `VARCHAR` (cohérent avec `EnumType.STRING`).
- Colonne géographique : `geom geometry(Point, 4326)` + `CREATE INDEX idx_<table>_geom ON <table> USING GIST (geom);`
- Compositions : `ON DELETE CASCADE` sur les clés étrangères des parties (jour_itineraire, activite_programmee).
- Contraintes : `duree_jours BETWEEN 1 AND 14`, `note BETWEEN 1 AND 5`, unicité `(voyageur_id, lieu_id)` sur favori et avis,
  unicité de l'email utilisateur.
- Héritage JOINED : table `utilisateur` + tables `voyageur`, `administrateur` (même id) ; idem `lieu` / `monument`.

## Données de test minimales

Villes (Marrakech, Fès, Tanger, Meknès, Rabat, Casablanca), une dizaine de monuments connus avec coordonnées
réelles et `code_api_vision` (ex. `KOUTOUBIA`, `HASSAN_II`, `BAB_MANSOUR`), quelques lieux par catégorie,
plats par ville, numéros d'urgence nationaux, un compte admin et un compte voyageur (mots de passe BCrypt).
