---
name: api-externe
description: Intégrer ou modifier un appel à une API externe gratuite (Open-Meteo pour la météo, Nominatim pour le géocodage, Overpass pour l'import des lieux, Frankfurter pour les devises) depuis le back-end Spring.
---

# API externes

Toutes les API sont appelées **par le back-end** (`RestClient`), jamais par Angular. Aucune clé, aucune
carte bancaire. Chaque client vit dans `commun/externe/` (une classe par API).

## Règles communes

- Timeout : connexion 2 s, lecture 5 s.
- Repli : si l'API échoue, renvoyer une réponse dégradée explicite (ex. météo indisponible) sans casser l'écran.
- Cache Caffeine (`@Cacheable`) avec la durée indiquée ci-dessous.
- Logger les erreurs (niveau WARN), sans données personnelles.

## Par API

| API | URL de base | Usage | Contraintes | Cache |
|---|---|---|---|---|
| Open-Meteo | `https://api.open-meteo.com/v1/forecast` | Météo actuelle (latitude, longitude) | Non commercial, < 10 000 appels/jour ; attribution CC BY 4.0 dans l'UI | 30 min par coordonnées arrondies à 0,01° |
| Nominatim | `https://nominatim.openstreetmap.org` | Adresse ↔ coordonnées | **1 requête/s maximum** pour toute l'appli ; en-tête `User-Agent` personnalisé obligatoire (nom du projet + contact) | 24 h |
| Overpass | `https://overpass-api.de/api/interpreter` | **Import initial** des lieux uniquement (script ou commande admin), jamais à l'exécution | Requêtes limitées à une ville à la fois | — (données stockées en base) |
| Frankfurter | `https://api.frankfurter.dev` | Conversion de devises (optionnel) | Gratuit, sans clé | 24 h |

## Nominatim : limiteur

Un seul bean partagé avec un limiteur à 1 requête/s (ex. `Semaphore` + délai, ou Bucket4j) ; les appels
excédentaires attendent ou sont servis depuis le cache.

## Partenaires (KKday, KiwiTaxi, GetTransfer, Airalo, SafetyWing, DiscoverCars)

Pas d'API : simples liens stockés en base (`Activite.lienReservation`, `ServiceVoyageur.lienExterne`).
