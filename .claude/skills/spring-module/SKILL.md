---
name: spring-module
description: Créer ou modifier du code back-end Spring Boot (entité JPA, DTO, repository, service, contrôleur REST, test) en suivant le modèle de domaine du projet. À utiliser pour toute tâche dans backend/.
---

# Module back-end Spring Boot

Avant de créer ou modifier une entité, lire `reference.md` (même dossier) : c'est le modèle de domaine officiel
(classes, attributs, énumérations, relations, cardinalités). Ne pas inventer d'attribut ni de relation.

## Organisation

Packages par domaine sous `ma.pfa.tourisme` (adapter au groupId réel) :
`compte`, `planning`, `exploration`, `reconnaissance`, `avis`, `admin`, `commun` (config, sécurité, erreurs).

Dans chaque package : `entity/`, `dto/`, `repository/`, `service/`, `controller/`.

## Règles

- Entités : noms et attributs exactement comme `reference.md`. Énumérations : `@Enumerated(EnumType.STRING)`.
- Héritage `Utilisateur` → `Voyageur`, `Administrateur` : `@Inheritance(strategy = InheritanceType.JOINED)`.
  Idem `Lieu` → `Monument`.
- Compositions (losange plein) : `cascade = CascadeType.ALL, orphanRemoval = true`.
- Attributs dérivés (`/budgetJournalier`, `/noteMoyenne`) : **non stockés**, calculés (méthode ou `@Formula`).
- Coordonnées : type `org.locationtech.jts.geom.Point` (SRID 4326) avec Hibernate Spatial.
- Relations `@ManyToOne(fetch = FetchType.LAZY)` par défaut ; jamais de `FetchType.EAGER` sur une collection.
- Contrôleurs : `@RestController`, préfixe `/api`, ressources au pluriel en français
  (`/api/voyages`, `/api/lieux`, `/api/avis`). Retourner des DTO (records Java), jamais des entités.
- Validation : `jakarta.validation` sur les DTO d'entrée, `@Valid` dans le contrôleur.
- Erreurs : exceptions métier + `@RestControllerAdvice` dans `commun` ; réponses JSON `{code, message}`.
- Sécurité : `@PreAuthorize("hasRole('VOYAGEUR')")` / `hasRole('ADMIN')` selon les acteurs du cas d'utilisation.
  L'administrateur n'a **aucun** endpoint de modification ou suppression d'avis.
- Listes : pagination (`Pageable`, `Page<Dto>`).
- Requêtes de proximité : requête native PostGIS `ST_DWithin(geom::geography, :point::geography, :rayon)`.

## Noms imposés par les diagrammes de séquence

`PlanningController`, `MoteurItineraire`, `ServiceBudget`, `ReconnaissanceController`, `AvisController`.

## Tests

Pour chaque service créé : un test JUnit 5 + Mockito des règles métier (cas nominal + cas d'erreur).
Lancer les tests via le sous-agent `test-runner`.
