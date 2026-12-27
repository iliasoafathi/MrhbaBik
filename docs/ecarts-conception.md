# Écarts entre le modèle de domaine et le diagramme de classes initial

À reporter à la fin dans `docs/MRHBABIKVF.drawio`, page 8 (diagramme de classes), sauf la section 5 (autres diagrammes).

- **Référence de départ :** `.claude/skills/spring-module/reference.md` au commit `ae5594e` (11/12/2026), transcription
  du diagramme. Le fichier draw.io n'a pas été relu : si un point y figure déjà, il n'y a rien à reporter.
- **État comparé :** entités JPA et migrations V1 à V12.
- **Tenue à jour :** ajouter une ligne dans la même tâche que tout changement du modèle (classe, attribut, type,
  cardinalité, relation, énumération, opération). Cocher la case une fois le diagramme corrigé ; ne pas supprimer la ligne.

## 1. Changements du modèle (à reporter)

| Reporté | Date | Classe | Changement | Raison | Code |
|---|---|---|---|---|---|
| [ ] | 13/12/2026 | Monument | Attribut ajouté : `nomAnglais : String [0..1]` | CLIP reconnaît mieux les noms anglais ; si vide, `nom` est envoyé à service-ia | V11, `214ccb3` |
| [ ] | 13/12/2026 | ReconnaissanceMonument | Signature : `identifier(codeMonument : String, candidats : List<Monument>) : Monument [0..1]` au lieu de `identifier() : Monument` | L'entité n'appelle pas le service IA : elle reçoit le code renvoyé et les monuments proches. Résultat null = non reconnu | `ReconnaissanceMonument` |
| [ ] | 13/12/2026 | FicheCulturelle | Type ajouté (objet valeur, sans table) : `histoire`, `epoque`, `styleArchitectural`, tous `String [0..1]` ; c'est le type de retour de `Monument.getFicheCulturelle()` | Regrouper le contenu culturel affiché (EF-27) | `FicheCulturelle` |
| [ ] | 26/12/2026 | Avis | Contrainte ajoutée : couple (voyageur, lieu) unique, soit au plus un avis d'un voyageur par lieu | Éviter qu'un voyageur pèse plusieurs fois sur la note moyenne ; il modifie ou supprime son avis | V12 |
| [ ] | 26/12/2026 | Voyageur | Opérations ajoutées : `modifierAvis(avis, texte, note)` et `supprimerAvis(avis)`, sur ses propres avis uniquement | Conséquence de l'avis unique ; la suppression est EF-30 | `AvisService` |

## 2. Précisions apportées par le code (report conseillé)

Le modèle initial ne disait pas que ces valeurs peuvent être absentes, ni que ces classes ont un identifiant.

| Reporté | Date | Classe | Précision | Raison | Code |
|---|---|---|---|---|---|
| [ ] | 11/12/2026 | Lieu | `categorie [0..1]` | Vide pour un monument, qui n'est pas une catégorie | V3 |
| [ ] | 11/12/2026 | Lieu | `/noteMoyenne [0..1]` | Vide tant que le lieu n'a aucun avis | `Lieu` |
| [ ] | 11/12/2026 | Avis | `sentiment [0..1]`, `scoreSentiment [0..1]` | Vides si service-ia est indisponible à la publication : l'avis est publié quand même (badge « Non analysé »), puis complété par la réanalyse périodique | V5, `AvisService`, `ReanalyseAvis` |
| [ ] | 11/12/2026 | ReconnaissanceMonument | `latitude [0..1]`, `longitude [0..1]` | Position GPS refusée ou indisponible | V5 |
| [ ] | 11/12/2026 | ReconnaissanceMonument | `photoUrl [0..1]`, **non renseigné dans le MVP** | Aucune photo n'est conservée (vie privée, selfies) ; stockage prévu dans les évolutions du cahier | V5, `ReconnaissanceService` |
| [ ] | 11/12/2026 | Voyage | `lienPartage [0..1]`, unique | Vide tant que le voyage n'est pas partagé | V4 |
| [ ] | 11/12/2026 | EvenementCulturel | `dateFin [0..1]` | Colonne facultative | V3 |
| [ ] | 11/12/2026 | JourItineraire | `id : Long` ajouté ; `numeroJour` unique dans un voyage | Identifiant exigé par JPA | V4 |
| [ ] | 11/12/2026 | ActiviteProgrammee | `id : Long` ajouté | Identifiant exigé par JPA | V4 |

## 3. Opérations réalisées ailleurs que dans la classe (à décider)

Le diagramme peut garder ces opérations, qui décrivent des responsabilités du domaine. Dans le code, elles sont dans
la couche service.

| Opération du diagramme | Où elle est dans le code |
|---|---|
| `Utilisateur.sInscrire()`, `seConnecter()` | `AuthService` |
| `Utilisateur.seDeconnecter()` | Navigateur : le jeton JWT est supprimé, rien côté serveur |
| `Utilisateur.modifierProfil()` | `ProfilService` |
| `Voyageur.creerVoyage()`, `Voyage.sauvegarder()` | `PlanningService.sauvegarder()` |
| `Voyage.genererItineraire()` | `MoteurItineraire.genererItineraire()` |
| `Voyageur.ajouterFavori()` | `FavoriService.ajouter()` |
| `Voyageur.reconnaitreMonument()` | `ReconnaissanceService.reconnaitre()`, ouvert aussi au Visiteur |
| `Voyageur.publierAvis()`, `modifierAvis()`, `supprimerAvis()` | `AvisService` |
| `Avis.analyserSentiment()` | `ServiceIa.analyserSentiment()`, appelé par `AvisService` (publication, modification) et `ReanalyseAvis` |
| `Lieu.estOuvert()` | `Horaires.statut()`, qui renvoie OUVERT, FERME, INCONNU ou ACCES_RESERVE au lieu d'un booléen |
| `Lieu.calculerNoteMoyenne()` | Formule SQL de l'attribut `noteMoyenne` ; pour les avis, `AvisRepository.resumer()` (moyenne et nombre d'avis) |
| `Activite.reserver()` | Simple lien `lienReservation` ouvert par le navigateur |

Sont bien dans l'entité : `Voyage.calculerRepartition()`, `Voyage.partager()`, `JourItineraire.calculerCoutJour()`,
`Lieu.calculerDistance()`, `Monument.getFicheCulturelle()`, `ReconnaissanceMonument.identifier()`. La recherche des
lieux à proximité calcule toutefois ses distances dans la requête PostGIS `LieuRepository.trouverAProximite()`.

Pas encore développées, à vérifier avec l'administration : `Administrateur.gererContenu()`, `consulterAvis()` et `consulterStatistiquesAvis()`.

## 4. Détails techniques (ne pas reporter)

- `geom` sur `Lieu` et `Ville` : point PostGIS calculé par la base à partir de `latitude` et `longitude`.
- Type `Date` du diagramme : `LocalDateTime` dans le code, sauf `LocalDate` pour les dates d'`EvenementCulturel`.
- `ActiviteProgrammee.creneau` reste une chaîne ; ses valeurs (Matin, Déjeuner, Après-midi, Soir) viennent de
  l'énumération interne `Creneau` du service de planification.
- Réanalyse des avis (`ReanalyseAvis`, tâche `@Scheduled`) : toutes les 10 minutes (`REANALYSE_AVIS_INTERVALLE`), les avis
  sans sentiment sont renvoyés à service-ia par lots de 20 au plus (`REANALYSE_AVIS_TAILLE_LOT`). Le lot s'arrête au
  premier échec, sans erreur, et le passage suivant reprend après l'avis en échec. Un avis modifié pendant l'analyse
  n'est pas écrasé. Aucune classe du domaine n'est ajoutée.
- Modifier un avis garde sa date de publication. Si le texte change alors que l'IA est indisponible, l'ancien sentiment
  est effacé.
- Tables `voyage_thematique` et `voyage_etape` : traduction de l'attribut `thematiques` et de la relation « étapes ».

Hors `FicheCulturelle`, les classes, les énumérations du domaine et les relations sont inchangées.

## 5. Autres diagrammes du draw.io (à reporter)

| Reporté | Date | Diagramme | Changement | Raison |
|---|---|---|---|---|
| [ ] | 13/12/2026 | Page 6, cas d'utilisation M4 | Le **Visiteur** est aussi acteur de EF-25 à EF-27 ; l'historique reste réservé au **Voyageur** | Scanner sans compte ; sans voyageur, aucune `ReconnaissanceMonument` n'est créée |
| [ ] | 13/12/2026 | Page 1, cas d'utilisation global | Même correction si la reconnaissance y est réservée au Voyageur | Idem |
| [ ] | 13/12/2026 | Page 10, séquence « Reconnaître un monument » | `compresserImage` est fait par le navigateur avant l'envoi ; recherche des monuments proches **avant** l'appel à l'IA ; cas « service indisponible » et « aucun monument proche » ajoutés | Voir `docs/sequences.md` |
| [ ] | 26/12/2026 | Page 7, cas d'utilisation M5 | « Modifier son avis » ajouté pour le Voyageur | Un seul avis par lieu : il doit pouvoir le corriger |
| [ ] | 27/12/2026 | Page 4, cas d'utilisation M2 | Le **Visiteur** génère un itinéraire (EF-15 à EF-17) mais n'en voit qu'un aperçu flouté ; le programme complet est affiché après inscription ou connexion | Inviter le visiteur à créer un compte |
| [ ] | 26/12/2026 | Page 11, séquence « Publier un avis » | Cas « IA indisponible » (avis publié sans sentiment) et « avis déjà publié » ajoutés ; réanalyse périodique des avis non analysés | Voir `docs/sequences.md` |
