---
name: angular-feature
description: Créer ou modifier une fonctionnalité, un écran, un composant ou un service Angular de la PWA (frontend/). À utiliser pour tout travail d'interface, de navigation, de carte ou de graphiques.
---

# Fonctionnalité Angular (PWA)

## Organisation

```
src/app/
  core/        auth (service, intercepteur JWT, guards), modèles partagés, config
  shared/      composants réutilisables (badge sentiment, carte de lieu, chargement, erreur)
  features/    dashboard/ planning/ exploration/ reconnaissance/ avis/ compte/ admin/
```

Une feature = un dossier dans `features/`, chargé en **lazy loading** depuis les routes.
Composants **standalone**. Section `admin/` protégée par un guard de rôle `ADMIN`.

## Règles

- Appels HTTP uniquement vers `/api/...` (relatif) via un service de la feature ; en dev, `proxy.conf.json`
  redirige `/api` vers Spring Boot. Jamais d'appel direct à une API externe ou au service IA.
- Modèles TypeScript alignés sur les DTO du back-end (mêmes noms de champs).
- UI : Angular Material ; conception **mobile d'abord** (360 px), responsive jusqu'à 1440 px.
- Carte : Leaflet + tuiles OpenStreetMap, attribution « © OpenStreetMap contributors » toujours visible.
- Graphiques admin : Chart.js via `ng2-charts`.
- Caméra : `<input type="file" accept="image/*" capture="environment">`. Redimensionner l'image dans un canvas
  (côté max 1024 px, JPEG ~0,8) avant envoi ; refuser > 5 Mo.
- GPS : `navigator.geolocation`, gérer le refus de permission avec un message clair.
- Badges de sentiment : POSITIF vert, NEUTRE gris, NEGATIF rouge (composant partagé).
- États de chargement et d'erreur sur chaque écran qui appelle l'API ; jamais d'écran blanc.
- Textes de l'interface en français.

## PWA

- `@angular/pwa` installé ; `ngsw-config.json` : ressources de l'app en cache, `dataGroups` en stratégie
  `freshness` pour `/api/voyages/**` (consultation hors-ligne des voyages sauvegardés).
- `SwUpdate` : proposer « Nouvelle version disponible » à l'utilisateur.
- Rappel : `ng serve` n'active pas le service worker ; tester la PWA avec `ng build` servi par Nginx.

## Tests

Tests **Vitest** (builder `@angular/build:unit-test`, globals `describe`/`it`/`expect`/`vi`), pas Jasmine ni Karma :
espions avec `vi.spyOn` / `vi.fn`. Un test par service de feature (appels HTTP mockés avec
`provideHttpClientTesting()` et `HttpTestingController`). Lancement non interactif : `npx ng test --watch=false`.
