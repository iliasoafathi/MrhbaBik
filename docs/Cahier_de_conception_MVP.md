# Cahier de conception MVP – Assistance touristique intelligente

Mis à jour le 11 décembre 2026

## Présentation du projet

Le projet livre une application web progressive (PWA) qui accompagne le touriste au Maroc, de la préparation de l'itinéraire à la visite sur le terrain, avec deux fonctions d'intelligence artificielle : la reconnaissance de monuments et l'analyse de sentiments des avis.

**Contexte.** Les voyageurs font face à une information dispersée : hébergement, transport, restauration, découverte culturelle et budget.

**Objectifs.**

- Centraliser l'expérience touristique : météo, services de transport, urgences, planification et réservations dans une seule interface.
- Personnaliser les itinéraires selon la durée, le budget, les centres d'intérêt et le profil du voyageur.
- Enrichir la visite culturelle par l'IA : identifier un monument par photo et consulter des avis classés automatiquement.

**Périmètre.** Le document décrit uniquement le MVP : les fonctions indispensables pour une démonstration complète dans le cadre du PFA. La réservation se fait par redirection vers les partenaires, sans paiement intégré.

## Acteurs

Le système distingue trois acteurs humains et cinq systèmes externes ; le Voyageur hérite de tout ce que peut faire le Visiteur.

| Acteur | Type | Rôle |
| --- | --- | --- |
| Visiteur | Humain, non authentifié | Consulte le tableau de bord, les lieux, le catalogue, les avis ; génère un itinéraire dont il ne voit qu'un aperçu flouté ; s'inscrit |
| Voyageur | Humain, authentifié (hérite du Visiteur) | Sauvegarde et partage ses voyages, gère ses favoris, publie des avis, reconnaît des monuments |
| Administrateur | Humain, authentifié | Gère le contenu touristique ; consulte les avis et leurs statistiques, sans les modifier |
| API Météo (Open-Meteo) | Système externe | Fournit la météo locale |
| Services OpenStreetMap | Système externe | Fond de carte, données des lieux, géocodage |
| Plateformes partenaires | Système externe | Reçoivent les redirections de réservation (KKday, KiwiTaxi, GetTransfer, Airalo, SafetyWing, DiscoverCars) |
| API IA Vision | Micro-service interne | Reconnaît un monument à partir d'une photo |
| API IA NLP | Micro-service interne | Classe un avis en positif, neutre ou négatif |

## Exigences fonctionnelles

Le MVP couvre 33 exigences réparties sur six modules ; chaque exigence correspond à un cas d'utilisation des diagrammes.

| ID | Module | Exigence | Acteur |
| --- | --- | --- | --- |
| EF-01 | M0 Compte | S'inscrire avec nom, prénom, e-mail et mot de passe (données validées) | Visiteur |
| EF-02 | M0 Compte | S'authentifier par e-mail et mot de passe (session JWT) | Visiteur, Admin |
| EF-03 | M0 Compte | ~~Réinitialiser son mot de passe oublié~~ **Hors MVP** (nécessite l'envoi d'e-mails, voir « Hors périmètre MVP et évolutions ») | Visiteur |
| EF-04 | M0 Compte | Gérer son profil et ses préférences (langue, devise) | Voyageur |
| EF-05 | M0 Compte | Se déconnecter | Voyageur, Admin |
| EF-06 | M1 Tableau de bord | Afficher un accueil contextualisé : salutation selon l'heure et position GPS | Visiteur |
| EF-07 | M1 Tableau de bord | Afficher la météo locale | Visiteur |
| EF-08 | M1 Tableau de bord | Suggérer des activités selon la météo (balades, remparts, jardins) | Visiteur |
| EF-09 | M1 Tableau de bord | Consulter les services voyageurs (transport, eSIM, assurance, location) et accéder au partenaire | Visiteur |
| EF-10 | M1 Tableau de bord | Consulter les numéros d'urgence et appeler en un clic | Visiteur |
| EF-11 | M1 Tableau de bord | Consulter les actualités culturelles et le détail d'un événement | Visiteur |
| EF-12 | M2 Planning | Choisir la ville principale et des étapes facultatives | Visiteur |
| EF-13 | M2 Planning | Choisir la durée du séjour, de 1 à 14 jours | Visiteur |
| EF-14 | M2 Planning | Définir devise, standing, thématiques et compagnons de voyage | Visiteur |
| EF-15 | M2 Planning | Générer automatiquement un programme jour par jour ; aperçu flouté pour le Visiteur, programme complet après inscription ou connexion | Visiteur |
| EF-16 | M2 Planning | Calculer le budget global et journalier, réparti 40 % hébergement, 30 % restauration, 30 % transports et visites | Visiteur |
| EF-17 | M2 Planning | Présenter les plats emblématiques de la région | Visiteur |
| EF-18 | M2 Planning | Sauvegarder un voyage (authentification requise) | Voyageur |
| EF-19 | M2 Planning | Consulter, partager par lien et supprimer ses voyages | Voyageur |
| EF-20 | M3 Exploration | Lister les lieux à proximité avec distance et statut d'ouverture | Visiteur |
| EF-21 | M3 Exploration | Filtrer les lieux par catégorie (mosquée, musée, café, restaurant, hôtel…) | Visiteur |
| EF-22 | M3 Exploration | Rechercher et filtrer le catalogue d'activités | Visiteur |
| EF-23 | M3 Exploration | Réserver une activité ou un transfert par redirection vers le partenaire | Visiteur |
| EF-24 | M3 Exploration | Ajouter ou retirer un lieu des favoris et les afficher sur une carte | Voyageur |
| EF-25 | M4 Vision IA | Prendre ou importer une photo d'un monument | Visiteur |
| EF-26 | M4 Vision IA | Identifier le monument (CLIP zero-shot filtré par GPS, ou par ville si la position est refusée) ; historique enregistré, sans la photo, pour le Voyageur connecté uniquement | Visiteur |
| EF-27 | M4 Vision IA | Afficher la fiche culturelle si le score atteint le seuil, sinon proposer une recherche manuelle | Visiteur |
| EF-28 | M5 Avis IA | Consulter les avis d'un lieu avec badge et filtre par sentiment | Visiteur |
| EF-29 | M5 Avis IA | Publier un avis analysé automatiquement (positif, neutre, négatif) | Voyageur |
| EF-30 | M5 Avis IA | Modifier ou supprimer son propre avis (un seul avis par lieu) | Voyageur |
| EF-31 | Administration | Gérer le contenu : lieux, monuments, activités, événements, numéros d'urgence, plats | Admin |
| EF-32 | Administration | Consulter l'ensemble des avis, sans modification ni suppression | Admin |
| EF-33 | Administration | Consulter les statistiques des sentiments, filtrées par lieu et période | Admin |

## Exigences non fonctionnelles

Les cibles chiffrées ci-dessous sont des objectifs de conception pour le MVP, à vérifier lors des tests sur un PC portable étudiant.

| ID | Catégorie | Exigence | Cible |
| --- | --- | --- | --- |
| ENF-01 | Performance | Réponse des API métier (hors IA) | < 500 ms |
| ENF-02 | Performance | Recherche des lieux à proximité (index spatial PostGIS) | < 200 ms |
| ENF-03 | Performance | Reconnaissance d'un monument sur CPU | < 2 s |
| ENF-04 | Performance | Analyse de sentiment d'un avis | < 1 s |
| ENF-05 | Performance | Génération d'un itinéraire de 14 jours | < 3 s |
| ENF-06 | Sécurité | Mots de passe hachés (BCrypt), jamais stockés en clair | Obligatoire |
| ENF-07 | Sécurité | Authentification JWT et contrôle d'accès par rôle (VOYAGEUR, ADMIN) | Obligatoire |
| ENF-08 | Sécurité | HTTPS pour la démo sur téléphone (caméra et GPS l'exigent) | Obligatoire |
| ENF-09 | Sécurité | Validation des entrées et des fichiers envoyés (type image, taille) | ≤ 5 Mo par photo |
| ENF-10 | Disponibilité | Consultation hors-ligne d'un itinéraire sauvegardé (service worker) | Obligatoire |
| ENF-11 | Disponibilité | Fonctionnement dégradé si une API externe ou le service IA ne répond pas (message clair, pas de plantage) | Obligatoire |
| ENF-12 | Ergonomie | Interface responsive, conçue d'abord pour mobile | 360 px à 1440 px |
| ENF-13 | Ergonomie | PWA installable sur l'écran d'accueil | Android et iOS |
| ENF-14 | Ergonomie | Langue de l'interface : français ; anglais et arabe en option | FR obligatoire |
| ENF-15 | Maintenabilité | Architecture en couches : contrôleurs, services, dépôts ; API documentée (OpenAPI) | Obligatoire |
| ENF-16 | Maintenabilité | Migrations de la base versionnées (Flyway), code sous Git | Obligatoire |
| ENF-17 | Portabilité | Lancement complet en une commande (Docker Compose) | Obligatoire |
| ENF-18 | Coût | Aucune dépendance payante : API gratuites, modèles open source | 0 € |
| ENF-19 | Conformité | Attribution affichée : © OpenStreetMap contributors, Open-Meteo (CC BY 4.0) | Obligatoire |

## Contraintes techniques et d'optimisation

La partie IA (PyTorch) est le seul composant lourd ; les règles ci-dessous gardent la stack fluide sur un PC de 8 à 16 Go de RAM.

**Service IA**

- Un seul micro-service `service-ia` avec deux endpoints (`/recognize`, `/sentiment`) : une seule instance de PyTorch en mémoire.
- PyTorch en version CPU uniquement (`--index-url https://download.pytorch.org/whl/cpu`) : image Docker beaucoup plus légère, aucune carte graphique requise.
- Modèles chargés une seule fois au démarrage, jamais à chaque requête.
- Vecteurs texte des monuments pré-calculés au démarrage : chaque requête n'encode que la photo.
- Cache Hugging Face monté dans un volume Docker : téléchargement des modèles une seule fois.
- Photos redimensionnées côté navigateur avant envoi (par exemple 1024 px de côté) : moins de réseau, moins de calcul.

**Back-end et base de données**

- Index spatial GiST sur les coordonnées ; requêtes de proximité avec `ST_DWithin`.
- Filtrage GPS des monuments candidats (rayon d'environ 1 km) avant l'appel IA : meilleure précision, moins de calcul.
- Cache Caffeine : météo environ 30 min par ville, taux de change 24 h, résultats Nominatim.
- Lieux importés une seule fois depuis Overpass vers PostgreSQL ; aucun appel Overpass pendant l'utilisation.
- Pagination des listes (lieux, activités, avis) et DTO allégés pour les réponses.
- Délai d'expiration et repli sur les appels externes (IA, météo) pour respecter ENF-11.

**Front-end PWA**

- Chargement différé (lazy loading) par module Angular, dont la section `/admin`.
- Service worker : fichiers de l'application en cache ; stratégie « fraîcheur d'abord » pour les voyages sauvegardés, avec repli sur le cache hors-ligne.
- Mise à jour signalée à l'utilisateur via `SwUpdate`.

**Respect des services gratuits**

- Nominatim : au plus 1 requête par seconde pour toute l'application, User-Agent personnalisé, résultats en cache.
- Open-Meteo : usage non commercial, moins de 10 000 appels par jour.
- Tuiles OpenStreetMap : usage léger, attribution visible.
- Tous les appels externes passent par le back-end, jamais directement depuis le navigateur (sauf les tuiles de carte).

## Architecture et stack technique

La stack retenue est Angular (PWA) + Spring Boot + PostgreSQL/PostGIS + un micro-service Python pour l'IA, entièrement gratuite et lançable en local avec Docker Compose.

```
┌──────────────────────────────┐      carte      ┌──────────────────────┐
│ PWA Angular                  │ ──────────────► │ Tuiles OpenStreetMap │
│ Voyageur, Visiteur, /admin   │                 └──────────────────────┘
└──────────────┬───────────────┘
               │ HTTPS · REST + JWT
┌──────────────▼───────────────┐
│ Back-end Spring Boot         │
│ Contrôleurs, services, JPA   │
│ Spring Security + JWT        │
│ Cache Caffeine               │
└───┬──────────────┬───────────┴──────────────┐
    │ JDBC         │ HTTP / JSON              │ HTTP + cache
┌───▼──────────┐ ┌─▼────────────────────┐ ┌───▼────────────────────┐
│ PostgreSQL + │ │ service-ia (FastAPI) │ │ API externes gratuites │
│ PostGIS      │ │ /recognize · CLIP    │ │ Open-Meteo, Nominatim, │
│              │ │ /sentiment · XLM-R   │ │ Frankfurter            │
└──────────────┘ └──────────────────────┘ └────────────────────────┘
```

Le navigateur n'appelle que le back-end (et les tuiles de carte) ; le back-end orchestre la base, le service IA et les API externes, comme dans les diagrammes de séquence.

| Couche | Technologie | Rôle |
| --- | --- | --- |
| Front-end | Angular (TypeScript) + `@angular/pwa` | Application web installable, hors-ligne |
| Front-end | Angular Material | Composants d'interface |
| Front-end | Leaflet + tuiles OpenStreetMap | Carte des lieux et des favoris |
| Front-end | Chart.js (`ng2-charts`) | Statistiques de l'administrateur |
| Front-end | API du navigateur (caméra, Geolocation) | Photo et position GPS |
| Back-end | Spring Boot (Java), Spring Web, validation | API REST |
| Back-end | Spring Data JPA + Hibernate Spatial | Accès aux données, requêtes spatiales |
| Back-end | Spring Security + JWT, BCrypt | Authentification et rôles |
| Back-end | `RestClient` + Caffeine | Appels externes et cache |
| Back-end | Flyway, springdoc-openapi, Lombok | Migrations, documentation de l'API, productivité |
| Données | PostgreSQL + PostGIS | Base relationnelle et géographique |
| IA | Python, FastAPI, Uvicorn | Micro-service `service-ia` |
| IA | `transformers`, PyTorch CPU, Pillow | Inférence CLIP et XLM-RoBERTa |
| DevOps | Docker, Docker Compose, Nginx | Conteneurs, service de la PWA, proxy `/api` |
| DevOps | Git + GitHub | Versionnement |
| Tests | JUnit 5, Mockito, Jasmine/Karma, pytest, Postman | Tests par couche |
| Conception | draw.io, Figma, Jira ou Trello | UML, maquettes, suivi agile |

Optionnels si le temps le permet : MapStruct, Testcontainers, GitHub Actions, `ngx-translate`. Alternative JavaScript : React (Vite + `vite-plugin-pwa`) à la place d'Angular et NestJS + Prisma à la place de Spring Boot ; le reste ne change pas.

## API externes et service IA

Toutes les API utilisées sont gratuites et sans clé ; les deux fonctions d'IA tournent dans un micro-service Python interne, sans aucun entraînement de modèle.

**API externes**

| API | Usage | Conditions gratuites |
| --- | --- | --- |
| [Open-Meteo](https://open-meteo.com/en/terms) | Météo du tableau de bord | Non commercial ; < 10 000 appels/jour, 5 000/heure, 600/minute ; attribution CC BY 4.0 |
| Tuiles OpenStreetMap + Leaflet | Fond de carte | Usage léger, attribution obligatoire |
| [Overpass API](https://wiki.openstreetmap.org/wiki/Overpass_API) | Import initial des lieux (monuments, mosquées, cafés, hôtels, restaurants) | Gratuit, charge raisonnable |
| [Nominatim](https://wiki.openstreetmap.org/wiki/Nominatim) | Adresse ↔ coordonnées | 1 requête/s maximum, User-Agent personnalisé, cache |
| [Frankfurter](https://frankfurter.dev/) (optionnel) | Conversion de devises, MAD inclus | Gratuit, sans clé |

Les plateformes partenaires (KKday, KiwiTaxi, GetTransfer, Airalo, SafetyWing pour l'assurance voyage, DiscoverCars pour la location de voiture) sont de simples liens de redirection stockés en base, sans appel d'API.

**Micro-service `service-ia` (Python, FastAPI)**

| Endpoint | Modèle | Entrée | Sortie |
| --- | --- | --- | --- |
| `POST /recognize` | `openai/clip-vit-base-patch32`, zero-shot | Photo + liste des monuments candidats (filtrés par GPS) | `{codeMonument, scoreConfiance}` |
| `POST /sentiment` | `cardiffnlp/twitter-xlm-roberta-base-sentiment` | Texte de l'avis | `{sentiment, score}` |

**Reconnaissance de monuments (CLIP zero-shot).** La photo est comparée à des phrases du type « a photo of Koutoubia Mosque in Marrakech, Morocco », une par monument candidat, avec son nom anglais (attribut `nomAnglais` de `Monument`, ou `nom` s'il est vide) : CLIP reconnaît mieux « Hassan Tower » que « Tour Hassan ». S'y ajoutent plusieurs classes négatives : rue ou bâtiment ordinaire, portrait sans bâtiment visible, pièce moderne ordinaire, nourriture, paysage naturel (montagnes ou désert), capture d'écran, image vide. Si une classe négative est la plus proche, aucun monument n'est reconnu ; sinon, le monument le plus proche est retenu si son score atteint le seuil (0,6 au départ, calibré sur un jeu de réglage de 40 photos ; les chiffres finaux seront mesurés sur un jeu de test séparé). Les classes négatives restent étroites, pour ne pas écarter un selfie devant un monument ni l'intérieur d'une médersa ou d'un palais. Aucune collecte de photos n'est nécessaire.

**Analyse de sentiments.** Le modèle renvoie directement trois classes (positif, neutre, négatif), entraîné sur 8 langues dont le français, l'anglais et l'arabe ; la darija n'en fait pas partie et doit être testée.

**Solutions de comparaison (non retenues pour le MVP).** Google Cloud Vision Landmark Detection (1 000 images/mois gratuites, carte bancaire requise) et l'API Gemini (free tier, quotas variables) peuvent servir de point de comparaison dans le rapport.

## Développement local et tests

Tout le projet se développe et se teste sur un PC, sans hébergement : PostgreSQL et le service IA tournent dans Docker, Spring Boot et Angular en natif pour garder le rechargement rapide.

**Organisation en local**

| Composant | Lancement | Raison |
| --- | --- | --- |
| PostgreSQL + PostGIS | Docker | Rien à installer sur le PC |
| service-ia | Docker | Évite d'installer PyTorch sur chaque PC |
| Spring Boot | Depuis l'IDE (IntelliJ), DevTools | Rechargement rapide et débogage |
| Angular | `ng serve` + `proxy.conf.json` vers `/api` | Rechargement à chaud, pas de problème CORS |

- Profil Spring `mock` : fausses réponses IA pour les coéquipiers qui ne lancent pas le service IA.
- Données de test (villes, monuments, lieux) chargées par Flyway au démarrage.
- Configuration de PC conseillée : 8 Go de RAM minimum, 16 Go recommandés, environ 10 Go de disque, aucune carte graphique.

**Tester la PWA**

`ng serve` n'active pas le service worker : la PWA se teste avec le build de production (`ng build`), servi par le conteneur Nginx du `docker-compose`.

1. Sur le PC (`localhost` est une origine sécurisée) : Chrome DevTools, onglet Application → Manifest, Service Workers, Cache Storage ; onglet Network → Offline pour le hors-ligne ; Sensors pour simuler une position GPS.
2. Sur Android : débogage USB et port forwarding via `chrome://inspect` ; le téléphone ouvre `http://localhost:<port>` et tout fonctionne (caméra, GPS, installation).
3. Sur tout téléphone, iPhone compris : tunnel HTTPS gratuit (`cloudflared tunnel --url http://localhost:<port>` ou `ngrok http <port>`). C'est aussi la solution pour la soutenance ; le PC doit rester allumé.
4. Après un nouveau build : cocher « Update on reload » ou désinscrire le service worker pour éviter l'ancienne version en cache.

**Tests**

| Couche | Outils | Contenu |
| --- | --- | --- |
| Back-end | JUnit 5, Mockito | Services métier (itinéraire, budget), contrôleurs, sécurité |
| Front-end | Jasmine/Karma | Composants et services Angular |
| API | Postman, Swagger UI | Scénarios de bout en bout des endpoints |
| IA | pytest + jeu de test | \~30 photos (monuments et non-monuments) et \~30 avis FR/EN/AR pour calibrer les seuils et mesurer la précision |
| PWA | Checklist DevTools | Manifest, service worker, hors-ligne, installation, caméra, GPS |

## Hors périmètre MVP et évolutions

Ces fonctions sont volontairement exclues du MVP ; elles constituent les perspectives du rapport.

| Évolution | Intérêt |
| --- | --- |
| Réinitialisation du mot de passe oublié (EF-03), par lien envoyé par e-mail | Autonomie du voyageur ; exige un service d'envoi d'e-mails (SMTP), absent du MVP |
| Stockage des photos de reconnaissance, avec consentement et durée de conservation | Historique illustré ; dans le MVP, aucune photo n'est conservée (vie privée, selfies) |
| Photos de référence pour les monuments mal reconnus (CLIP hybride) | Meilleure précision sur les monuments peu connus, sans changer de modèle |
| Classifieur entraîné par transfer learning (MobileNet, EfficientNet) | Métriques comparables (précision, matrice de confusion) |
| Fine-tuning du modèle de sentiments sur des avis touristiques et la darija | Meilleure analyse des avis locaux |
| Annulation du partage d'un voyage (EF-19) : désactiver le lien public sans supprimer le voyage | Contrôle de la diffusion ; dans le MVP, le lien reste valide jusqu'à la suppression du voyage |
| Paiement intégré et réservation par API partenaire | Réservation sans quitter l'application |
| Notifications push (événements, rappels de voyage) | Engagement des utilisateurs |
| Modération des avis par l'administrateur | Contrôle du contenu publié |
| Itinéraire optimisé par trajets réels (calcul d'itinéraire routier) | Programme plus réaliste |
| Interface complète en anglais et en arabe | Public international |
| Intégration continue (GitHub Actions) et hébergement permanent | Application accessible en continu |

## Livrables de conception UML

La conception tient dans un fichier draw.io de 11 pages, chacune liée à des exigences et à une partie du code.

| Page | Diagramme | Exigences | Traduction dans le code |
| --- | --- | --- | --- |
| 1 | Cas d'utilisation global | Toutes | Périmètre de l'application |
| 2 | CU M0 – Gestion du compte | EF-01 à EF-05 | Spring Security, JWT |
| 3 | CU M1 – Tableau de bord | EF-06 à EF-11 | Module Angular dashboard + API météo |
| 4 | CU M2 – Planning de voyage | EF-12 à EF-19 | `PlanningController`, `MoteurItineraire` |
| 5 | CU M3 – Exploration et réservations | EF-20 à EF-24 | Requêtes PostGIS, Leaflet |
| 6 | CU M4 – Reconnaissance IA | EF-25 à EF-27 | `ReconnaissanceController` + `/recognize` |
| 7 | CU M5 – Avis et sentiments | EF-28 à EF-30, EF-32, EF-33 | `AvisController` + `/sentiment` |
| 8 | Diagramme de classes | Toutes | Entités JPA, compositions en `cascade = ALL`, énumérations Java |
| 9 | Séquence – Générer un itinéraire | EF-12 à EF-18 | Flux contrôleur → moteur → budget → base |
| 10 | Séquence – Reconnaître un monument | EF-25 à EF-27 | Flux photo → contrôleur → service IA → fiche |
| 11 | Séquence – Publier un avis | EF-29 | Flux avis → service IA → base → badge |

**Choix de modélisation à retenir.** Le Visiteur et le Voyageur sont deux rôles d'une même personne (généralisation) ; les attributs dérivés sont notés « / » (`/budgetJournalier`, `/noteMoyenne`) ; la répartition du budget est calculée par `Voyage.calculerRepartition()` ; l'administrateur consulte les avis sans les modifier.
