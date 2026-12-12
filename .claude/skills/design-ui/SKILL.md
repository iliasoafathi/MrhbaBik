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
| `--c-foret` | `#18534F` | Forêt | Titres, texte principal, barre de navigation, fonds sombres |
| `--c-sarcelle` | `#226D68` | Sarcelle | Couleur principale : boutons principaux, liens, éléments actifs, focus |
| `--c-sable` | `#D6955B` | Sable | Accent décoratif : icônes, illustrations, étoiles de note, puces, bordure active, dégradés |
| `--c-creme` | `#FEEAA1` | Crème | Mises en avant : bandeau météo, badges, encarts « conseil », surbrillance |
| `--c-menthe` | `#ECF8F6` | Menthe | Fond de page, fonds de sections et de champs |
| `--c-blanc` | `#FFFFFF` | Blanc | Fond des cartes et des dialogues |
| `--c-sable-texte` | `#935925` | Sable foncé (dérivé) | Seule version du sable autorisée **en texte** |

### Contraste (mesuré, WCAG AA = 4,5 pour le texte courant)

| Combinaison | Ratio | Autorisé pour |
|---|---|---|
| Forêt sur blanc / menthe / crème | 8,8 / 8,1 / 7,3 | Tout texte |
| Sarcelle sur blanc / menthe / crème | 6,1 / 5,6 / 5,1 | Tout texte |
| Blanc sur sarcelle / forêt | 6,1 / 8,8 | Texte des boutons et de la navigation |
| Sable foncé `#935925` sur blanc / menthe / crème | 5,7 / 5,2 / 4,7 | Texte d'accent |
| Forêt sur sable | 3,5 | **Seulement** texte ≥ 18,7 px gras ou icônes |
| Sable sur blanc | 2,5 | **Jamais** pour du texte |

Règles : **jamais de texte `#D6955B`** ; bouton principal = fond sarcelle + texte blanc ; le sable reste décoratif.

### Couleurs d'état (badges de sentiment, messages)

- Positif : fond `#ECF8F6`, texte `#18534F`, icône `sentiment_satisfied`.
- Neutre : fond `#F3F1EC`, texte `#4A4A4A`, icône `sentiment_neutral`.
- Négatif : fond `#FBE9E7`, texte `#8C2F1B`, icône `sentiment_dissatisfied`.
- Ne jamais transmettre un état par la couleur seule : toujours une icône ou un mot.

## Jetons de style (`src/styles/_tokens.scss`, exposés en variables CSS sur `:root`)

```scss
:root {
  --c-foret: #18534F; --c-sarcelle: #226D68; --c-sable: #D6955B; --c-sable-texte: #935925;
  --c-creme: #FEEAA1; --c-menthe: #ECF8F6; --c-blanc: #FFFFFF;
  --texte: var(--c-foret); --texte-doux: #4F6F6C; --fond: var(--c-menthe); --surface: var(--c-blanc);
  --bordure: #D5E8E5;
  --rayon-s: 8px; --rayon-m: 16px; --rayon-l: 24px; --rayon-pilule: 999px;
  --ombre-1: 0 1px 2px rgba(24, 83, 79, .06), 0 2px 8px rgba(24, 83, 79, .06);
  --ombre-2: 0 4px 12px rgba(24, 83, 79, .10), 0 12px 32px rgba(24, 83, 79, .08);
  --espace: 8px; /* tous les espacements sont des multiples de 8 */
  --degrade-hero: linear-gradient(135deg, var(--c-sarcelle) 0%, var(--c-foret) 100%);
  --degrade-chaud: linear-gradient(135deg, var(--c-creme) 0%, var(--c-sable) 100%);
  --transition: 200ms cubic-bezier(.2, 0, 0, 1);
}
```

## Thème Angular Material (M3)

- Générer les palettes avec le schéma officiel : `ng generate @angular/material:theme-color`
  (primaire `#226D68`, tertiaire `#D6955B`, neutre proche de `#18534F`), puis l'appliquer dans `styles.scss`
  via `mat.theme(...)`. Ne pas recopier les couleurs à la main dans les composants.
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
- **Boutons** : principal = rempli sarcelle, texte blanc, rayon pilule, hauteur 48 px ; secondaire = contour sarcelle ;
  tertiaire = texte sarcelle. Un seul bouton principal par écran.
- **Champs** : apparence `outline`, fond blanc, rayon `--rayon-s`, libellé toujours visible, message d'erreur sous le champ.
- **Puces de filtre** : rayon pilule ; non sélectionnée = fond blanc, bordure `--bordure` ; sélectionnée = fond sarcelle,
  texte blanc.
- **Bandeau héros** (accueil, haut du planning) : `--degrade-hero`, texte blanc, salutation + météo dans une carte crème.
- **Encart conseil / astuce** : fond crème, icône sable, texte forêt.
- **États vides** : illustration ou grande icône sable, une phrase, un bouton d'action.
- **Chargement** : squelettes (blocs menthe animés), pas de spinner plein écran.
- Icônes : Material Symbols **Rounded**, 24 px.

## Mise en page

- **Mobile d'abord** (360 px) : marges latérales 16 px, une colonne, **barre de navigation en bas** (5 entrées max :
  Accueil, Planifier, Explorer, Scanner, Profil) avec l'entrée active en sarcelle.
- **≥ 1024 px** : barre de navigation latérale ou en haut, contenu centré, largeur max 1200 px, grilles de cartes
  en 2–3 colonnes.
- Bouton « Scanner un monument » mis en valeur (bouton central de la barre du bas, rond, sarcelle).
- Espacements : 8 / 16 / 24 / 32 / 48 px uniquement.

## Mouvement et accessibilité

- Transitions 150–250 ms (`--transition`) sur survol, ouverture, changement d'onglet ; rien de plus long.
- Respecter `prefers-reduced-motion` (désactiver les animations).
- Focus visible : anneau de 2 px sarcelle avec décalage de 2 px.
- Zones cliquables ≥ 44 × 44 px ; textes alternatifs sur toutes les images.

## Interdits

- Couleurs hors palette (pas de bleu, violet ou rouge Material par défaut).
- Texte sable `#D6955B`, texte gris clair illisible, texte sur photo sans voile sombre.
- Ombres dures, bordures épaisses, plus de deux niveaux d'ombre, dégradés multicolores.
- Styles en ligne dans les templates ; valeurs de couleur en dur dans les composants (utiliser les variables).
