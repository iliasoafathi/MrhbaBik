---
name: design-ui
description: Charte graphique et règles de design de la PWA (palette, typographie, composants, mise en page mobile). À utiliser pour tout écran, composant, style ou thème Angular Material, et pour toute refonte visuelle.
---

# Charte graphique — design moderne

Ambiance : voyage au Maroc, chaleureuse et apaisée (sable, lumière, sarcelle des zelliges). Moderne = beaucoup d'espace,
coins arrondis, ombres douces, une seule action principale par écran, typographie nette.

## Palette (seules couleurs autorisées, plus le blanc et les tons dérivés ci-dessous)

| Jeton CSS | Hex | Nom | Usage |
|---|---|---|---|
| `--c-sable` | `#D6955B` | Sable | **Couleur primaire** (identité) : bouton Scanner, onglet actif, surfaces de marque, illustrations, étoiles, dégradés |
| `--c-sable-action` | `#935925` | Sable foncé (dérivé) | Fond des boutons principaux pleins (texte blanc) et texte couleur sable |
| `--c-sarcelle` | `#226D68` | Sarcelle | **Couleur tertiaire** : liens, boutons secondaires, puces sélectionnées, focus, éléments d'information |
| `--c-foret` | `#18534F` | Forêt | Titres, texte principal, barre de navigation, fonds sombres |
| `--c-creme` | `#FEEAA1` | Crème | Mises en avant : bandeau météo, badges, encarts « conseil », surbrillance |
| `--c-menthe` | `#ECF8F6` | Menthe | Fond de page, fonds de sections et de champs |
| `--c-blanc` | `#FFFFFF` | Blanc | Fond des cartes et des dialogues |

### Contraste (mesuré, WCAG AA = 4,5 pour le texte courant)

| Combinaison | Ratio | Autorisé pour |
|---|---|---|
| Forêt sur blanc / menthe / crème | 8,8 / 8,1 / 7,3 | Tout texte |
| Sarcelle sur blanc / menthe / crème | 6,1 / 5,6 / 5,1 | Tout texte |
| Blanc sur sarcelle / forêt | 6,1 / 8,8 | Texte des boutons et de la navigation |
| Sable foncé `#935925` sur blanc / menthe / crème | 5,7 / 5,2 / 4,7 | Texte d'accent |
| Blanc sur sable foncé `#935925` | 5,7 | Texte des boutons principaux |
| Forêt sur sable | 3,5 | **Seulement** icônes ou texte ≥ 18,7 px gras (ex. icône du bouton Scanner) |
| Sable sur blanc | 2,5 | **Jamais** pour du texte |

Règles : **jamais de texte blanc ni de texte courant sur `#D6955B`**, et jamais de texte `#D6955B` sur fond clair.
Bouton principal = fond `#935925` + texte blanc. Le sable pur `#D6955B` sert aux grandes surfaces, aux icônes et au
bouton Scanner (icône forêt).

### Couleurs d'état (badges de sentiment, messages)

- Positif : fond `#ECF8F6`, texte `#18534F`, icône `sentiment_satisfied`.
- Neutre : fond `#F3F1EC`, texte `#4A4A4A`, icône `sentiment_neutral`.
- Négatif : fond `#FBE9E7`, texte `#8C2F1B`, icône `sentiment_dissatisfied`.
- Ne jamais transmettre un état par la couleur seule : toujours une icône ou un mot.

## Jetons de style (`src/styles/_tokens.scss`, exposés en variables CSS sur `:root`)

```scss
:root {
  --c-sable: #D6955B; --c-sable-action: #935925; --c-sarcelle: #226D68; --c-foret: #18534F;
  --c-creme: #FEEAA1; --c-menthe: #ECF8F6; --c-blanc: #FFFFFF;
  --texte: var(--c-foret); --texte-doux: #4F6F6C; --fond: var(--c-menthe); --surface: var(--c-blanc);
  --bordure: #D5E8E5;
  --rayon-s: 8px; --rayon-m: 16px; --rayon-l: 24px; --rayon-pilule: 999px;
  --ombre-1: 0 1px 2px rgba(24, 83, 79, .06), 0 2px 8px rgba(24, 83, 79, .06);
  --ombre-2: 0 4px 12px rgba(24, 83, 79, .10), 0 12px 32px rgba(24, 83, 79, .08);
  --espace: 8px; /* tous les espacements sont des multiples de 8 */
  --degrade-hero: linear-gradient(135deg, var(--c-creme) 0%, var(--c-sable) 100%); /* texte forêt : titres ≥ 24 px gras */
  --degrade-frais: linear-gradient(135deg, var(--c-menthe) 0%, #FFFFFF 100%);
  --transition: 200ms cubic-bezier(.2, 0, 0, 1);
}
```

## Thème Angular Material (M3)

- Générer les palettes avec le schéma officiel : `ng generate @angular/material:theme-color`
  (primaire `#D6955B`, tertiaire `#226D68`, neutre proche de `#18534F`), puis l'appliquer dans `styles.scss`
  via `mat.theme(...)`. Ne pas recopier les couleurs à la main dans les composants.
- En M3, le rôle `primary` du thème clair est un ton foncé de la palette sable (proche de `#935925`) avec texte blanc :
  c'est voulu, c'est ce qui rend les boutons lisibles. Vérifier que ce ton garde un contraste ≥ 4,5 avec `on-primary` ;
  sinon forcer `#935925` via les overrides.
- Ajuster les composants Material avec les mixins `*-overrides` (rayons, couleurs) plutôt qu'avec `::ng-deep`.
- Thème clair uniquement pour le MVP.

## Typographie

- Police : **Plus Jakarta Sans** (titres et texte), auto-hébergée via `@fontsource/plus-jakarta-sans`
  (pas d'appel à Google Fonts : la PWA doit fonctionner hors-ligne).
- Échelle : titre d'écran 28/36 px gras (700) ; titre de section 20/28 px (600) ; texte 16/24 px (400) ;
  secondaire 14/20 px ; légende 12/16 px. Jamais de texte courant < 14 px.
- Titres en forêt ; texte secondaire en `--texte-doux`.

## Composants

- **Cartes** : fond blanc, `--rayon-m`, `--ombre-1`, padding 16–24 px ; au survol `--ombre-2` + légère élévation
  (`translateY(-2px)`). Image en haut avec coins arrondis et ratio fixe 16:9.
- **Boutons** : principal = rempli `#935925` (primaire M3), texte blanc, rayon pilule, hauteur 48 px ;
  secondaire = contour sarcelle, texte sarcelle ; tertiaire = texte sarcelle. Un seul bouton principal par écran.
- **Champs** : apparence `outline`, fond blanc, rayon `--rayon-s`, libellé toujours visible, message d'erreur sous le champ.
- **Puces de filtre** : rayon pilule ; non sélectionnée = fond blanc, bordure `--bordure` ; sélectionnée = fond sarcelle,
  texte blanc (la sarcelle, tertiaire, marque les choix et l'information).
- **Bandeau héros** (accueil, haut du planning) : `--degrade-hero` (crème vers sable), salutation en forêt gras ≥ 24 px,
  météo dans une carte blanche ou crème.
- **Encart conseil / astuce** : fond crème, icône sable, texte forêt.
- **États vides** : illustration ou grande icône sable, une phrase, un bouton d'action.
- **Chargement** : squelettes (blocs menthe animés), pas de spinner plein écran.
- Icônes : Material Symbols **Rounded**, 24 px.

## Mise en page

- **Mobile d'abord** (360 px) : marges latérales 16 px, une colonne, **barre de navigation en bas** (5 entrées max :
  Accueil, Planifier, Explorer, Scanner, Profil) avec l'entrée active marquée en sable (pastille sable, icône forêt).
- **≥ 1024 px** : barre de navigation latérale ou en haut, contenu centré, largeur max 1200 px, grilles de cartes
  en 2–3 colonnes.
- Bouton « Scanner un monument » mis en valeur : bouton central de la barre du bas, rond, fond sable `#D6955B`,
  icône forêt.
- Espacements : 8 / 16 / 24 / 32 / 48 px uniquement.

## Mouvement et accessibilité

- Transitions 150–250 ms (`--transition`) sur survol, ouverture, changement d'onglet ; rien de plus long.
- Respecter `prefers-reduced-motion` (désactiver les animations).
- Focus visible : anneau de 2 px sarcelle avec décalage de 2 px (la sarcelle reste visible sur tous les fonds).
- Zones cliquables ≥ 44 × 44 px ; textes alternatifs sur toutes les images.

## Interdits

- Couleurs hors palette (pas de bleu, violet ou rouge Material par défaut).
- Texte `#D6955B` sur fond clair, texte blanc sur `#D6955B`, texte gris clair illisible, texte sur photo sans voile sombre.
- Ombres dures, bordures épaisses, plus de deux niveaux d'ombre, dégradés multicolores.
- Styles en ligne dans les templates ; valeurs de couleur en dur dans les composants (utiliser les variables).
