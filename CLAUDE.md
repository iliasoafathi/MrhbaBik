# CLAUDE.md — Assistance touristique intelligente (PFA)

PWA qui accompagne le touriste au Maroc : tableau de bord, planificateur d'itinéraire, exploration locale,
reconnaissance de monuments (IA) et avis analysés (IA). **MVP uniquement** : ne rien ajouter hors périmètre
sans le demander.

## Stack

Angular PWA · Spring Boot (Java) · PostgreSQL + PostGIS · `service-ia` Python (FastAPI, PyTorch CPU) · Docker Compose.

```
frontend/  backend/  service-ia/  docs/  docker-compose.yml
```

## Règles non négociables

- Toujours répondre en français.
- Le navigateur n'appelle que le back-end (`/api/...`), sauf les tuiles OpenStreetMap.
- Back-end en couches `controller → service → repository`, DTO en entrée/sortie, jamais d'entité exposée.
- Noms du domaine **en français, comme dans le diagramme de classes**.
- Visiteur = non connecté ; Voyageur = connecté ; Administrateur **consulte** les avis, ne les modifie jamais.
- Réservation = redirection vers le lien partenaire, aucun paiement.
- Un seul micro-service IA ; aucune dépendance payante, aucune API demandant une carte bancaire.
- **Ne jamais lire `docs/*.drawio`** (XML très lourd). Le modèle de domaine est dans
  `.claude/skills/spring-module/reference.md`.
- Tout changement du modèle de domaine (classe, attribut, type, cardinalité, relation, énumération, opération) est noté
  **dans la même tâche** dans `docs/ecarts-conception.md` et dans `reference.md`. L'utilisateur met à jour le draw.io.

## Hors périmètre (MVP)

- EF-03 Réinitialisation du mot de passe : nécessite l'envoi d'e-mails.
- Changement de mot de passe depuis le profil.
- Refresh token : jeton JWT unique valable 24 h, stocké en `localStorage`.

## Skills du projet (chargés seulement quand utiles)

| Tâche | Skill |
|---|---|
| Entité, DTO, repository, service, contrôleur Spring | `spring-module` |
| Feature ou écran Angular | `angular-feature` |
| Écran, style ou thème | `design-ui` |
| Migration de base, données de test | `flyway-migration` |
| Micro-service IA (CLIP, sentiments) | `service-ia` |
| Appel à Open-Meteo, Nominatim, Frankfurter | `api-externe` |
| Relecture avant commit (manuel : `/review <module>`) | `review` |

Sous-agents : `test-runner` (lance les tests, ne renvoie que les échecs), `code-reviewer` (relecture en lecture seule).

## Méthode de travail

1. Une exigence (EF-xx) par tâche ; plan court avant toute tâche de plus de quelques fichiers.
2. Ordre : socle + Docker → entités + Flyway → auth JWT → M1 → M2 → M3 → service-ia → M4 → M5 → admin → PWA.
3. Après chaque fonctionnalité : tests via le sous-agent `test-runner`.
4. Exigences détaillées : `docs/Cahier_de_conception_MVP.md` (lire seulement la section utile).
