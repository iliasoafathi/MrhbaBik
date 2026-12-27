# Modèle de domaine (source : diagramme de classes, version finale)

Notation : `/attribut` = dérivé (calculé, non stocké). Cardinalités lues « A [card côté A] — [card côté B] B ».

## Énumérations

| Enum | Valeurs |
|---|---|
| Thematique | EXPERIENCE_COMPLETE, HISTOIRE_PATRIMOINE, SAFARI_CULINAIRE, CULTURE_ARTISANAT, NATURE_RANDONNEE, DESERT_SAHARA, LUXE_SPA |
| Devise | MAD, EUR, USD, GBP, SAR, AED |
| Standing | STANDARD, RIAD_LUXE |
| TypeCompagnon | SOLO, COUPLE, FAMILLE, AMIS |
| PosteDepense | HEBERGEMENT (40 %), RESTAURATION (30 %), TRANSPORT_VISITES (30 %) |
| CategorieLieu | MOSQUEE, MUSEE, JARDIN, CAFE, RESTAURANT, HOTEL |
| Sentiment | POSITIF, NEUTRE, NEGATIF |
| TypeActivite | VISITE_GUIDEE, BILLET_MUSEE, LOISIR, TRANSFERT_TAXI |
| TypeService | TRANSPORT, ESIM, ASSURANCE, LOCATION |

Les monuments ne sont **pas** une catégorie : ce sont des instances de la sous-classe `Monument`.

## Classes

**Utilisateur** (abstraite) : id Long, nom String, prenom String, email String (unique), motDePasseHash String,
dateInscription Date — sInscrire(), seConnecter(email, mdp), seDeconnecter(), modifierProfil()

**Voyageur** extends Utilisateur : langue String, devisePreferee Devise —
creerVoyage(criteres), ajouterFavori(lieu), publierAvis(lieu, texte, note), modifierAvis(avis, texte, note),
supprimerAvis(avis), reconnaitreMonument(photo)

**Administrateur** extends Utilisateur : niveauAcces int —
gererContenu(), consulterAvis(), consulterStatistiquesAvis(lieu, periode) : Map<Sentiment, int>

**Voyage** : id Long, titre String, dureeJours int {1..14}, devise Devise, standing Standing,
compagnons TypeCompagnon, thematiques Set<Thematique> [1..*], budgetGlobal double, /budgetJournalier double
(= budgetGlobal / dureeJours), dateCreation Date, estPartage Boolean, lienPartage String —
genererItineraire(), calculerRepartition() : Map<PosteDepense, double>, sauvegarder(), partager() : String

**JourItineraire** : numeroJour int, titre String — calculerCoutJour() : double

**ActiviteProgrammee** : ordre int, creneau String, description String, coutEstime double

**Favori** : id Long, dateAjout Date

**Avis** : id Long, texte String, note int {1..5}, date Date, sentiment Sentiment [0..1],
scoreSentiment double [0..1] (vides tant que l'avis n'est pas analysé) —
analyserSentiment() : Sentiment

**ReconnaissanceMonument** : id Long, photoUrl String (null dans le MVP : photo non conservée), date Date, scoreConfiance double, latitude double,
longitude double — identifier(codeMonument, candidats) : Monument (null = non reconnu)

**Lieu** : id Long, nom String, categorie CategorieLieu, adresse String, latitude double, longitude double,
horaires String, /noteMoyenne double (= moyenne des notes des avis) —
calculerDistance(lat, lon), estOuvert(), calculerNoteMoyenne()

**Monument** extends Lieu : histoire String, epoque String, styleArchitectural String,
codeApiVision String (code renvoyé par service-ia), nomAnglais String [0..1] (nom envoyé à service-ia ;
si vide, nom) — getFicheCulturelle()

**Ville** : id Long, nom String, region String, latitude double, longitude double

**Plat** : id Long, nom String, description String, imageUrl String

**Activite** : id Long, titre String, type TypeActivite, description String, prix double, devise Devise,
lienReservation String — reserver() : String (renvoie le lien partenaire)

**Partenaire** : id Long, nom String, siteWeb String

**ServiceVoyageur** : id Long, nom String, type TypeService, lienExterne String

**EvenementCulturel** : id Long, titre String, description String, dateDebut Date, dateFin Date

**NumeroUrgence** : id Long, service String, numero String

## Relations

| Relation | Type | Cardinalités | Libellé |
|---|---|---|---|
| Voyageur, Administrateur → Utilisateur | Héritage | — | — |
| Monument → Lieu | Héritage | — | — |
| Voyageur — Voyage | Association | 1 — 0..* | planifie |
| Voyage ◆ JourItineraire | Composition | 1 — 1..14 | — |
| JourItineraire ◆ ActiviteProgrammee | Composition | 1 — 1..* | — |
| JourItineraire — Ville | Association | 0..* — 1 | se déroule à |
| ActiviteProgrammee — Lieu | Association | 0..* — 0..1 | concerne |
| Voyage — Ville | Association | 0..* — 1 | destination principale |
| Voyage — Ville | Association | 0..* — 0..* | étapes |
| Voyageur — Favori | Association | 1 — 0..* | possède |
| Favori — Lieu | Association | 0..* — 1 | référence (couple voyageur/lieu unique) |
| Voyageur — Avis | Association | 1 — 0..* | rédige |
| Avis — Lieu | Association | 0..* — 1 | porte sur (couple voyageur/lieu unique) |
| Administrateur ⇢ Avis | Dépendance | — | «consulte» (aucune relation stockée) |
| Voyageur — ReconnaissanceMonument | Association | 1 — 0..* | effectue |
| ReconnaissanceMonument — Monument | Association | 0..* — 0..1 | identifie (null = non reconnu) |
| Lieu — Ville | Association | 0..* — 1 | situé dans |
| Plat — Ville | Association | 0..* — 1 | spécialité de |
| Activite — Ville | Association | 0..* — 1 | se déroule à |
| Activite — Partenaire | Association | 0..* — 1 | proposée par |
| ServiceVoyageur — Partenaire | Association | 0..* — 1 | fourni par |
| EvenementCulturel — Ville | Association | 0..* — 0..1 | a lieu à |
| NumeroUrgence — Ville | Association | 0..* — 0..1 | valable pour (null = national) |

## Règles liées

- Répartition du budget fixe 40/30/30, calculée par `Voyage.calculerRepartition()` (pas de table).
- `Avis.sentiment` et `scoreSentiment` viennent de l'endpoint `/sentiment` de service-ia à la publication.
  Si l'IA est indisponible, l'avis est publié sans sentiment (« Non analysé ») et `ReanalyseAvis` le complète plus tard.
- Un voyageur a au plus un avis par lieu ; lui seul peut le modifier ou le supprimer.
- Un Visiteur peut générer un voyage sans le sauvegarder, mais n'en voit qu'un aperçu flouté tant qu'il n'est pas
  connecté ; seul un Voyageur connecté le persiste.
