# Évaluation de la reconnaissance de monuments

## Deux jeux de photos, deux usages

| Jeu | Contenu | Usage |
|---|---|---|
| **Réglage** | 92 photos de Wikimedia Commons : 58 des 12 monuments (6 pour KOUTOUBIA, HASSAN_II, TOUR_HASSAN, BAB_MANSOUR et PALAIS_BAHIA, 4 pour les autres) et 34 `AUCUN`, dont 24 de monuments absents de la base (3 par leurre) | Choisir les leurres, le poids de la distance, le seuil, les noms anglais et les classes négatives |
| **Test** | 70 autres photos de Wikimedia Commons : 5 par monument, dont 10 selfies, et 10 `AUCUN` | **Chiffres du rapport** |

Le jeu de réglage a servi à faire les choix : ses résultats sont donc optimistes et ne doivent pas être présentés comme
la précision de l'application. Le jeu de test ne doit servir qu'à mesurer : si un réglage est modifié après l'avoir
regardé, il devient un jeu de réglage et il faut d'autres photos.

Les photos ne sont pas commitées. Le jeu de réglage est dans `photos/`, avec l'auteur, la licence et l'URL de chaque
photo dans `photos/sources.csv`. Le jeu de test est dans `photos/test/` (ignoré par Git lui aussi), avec les mêmes
sous-dossiers : `<CODE>/`, `SELFIE_<CODE>/`, `AUCUN/`.

## Lancer (depuis `service-ia/`, service démarré)

```powershell
.venv\Scripts\python evaluation/evaluer_reconnaissance.py          # candidats : toute la ville
.venv\Scripts\python evaluation/evaluer_reconnaissance.py --gps    # candidats : moins de 1 km, comme l'application
.venv\Scripts\python evaluation/evaluer_reconnaissance.py --jeu test --gps   # jeu de test, réglages figés seulement
```

`--gps` simule un visiteur à 150 m au plus du monument (`--bruit-gps`) et envoie les distances, comme le back-end ;
`--rayon` change le rayon de recherche (en km).
`monuments.json` recopie les noms et coordonnées de la base (migrations V6 et V11) ; un test vérifie qu'ils concordent.

## Tableau comparatif, jeu de test (26/12/2026)

« Faux monuments » : un monument affiché alors que ce n'est pas le bon, toutes photos confondues.

| Étape | Jeu | Candidats | Reconnus | Faux monuments | Temps moyen |
|---|---|---|---|---|---|
| Référence | test | gps | 82 % (49/60) | 35 % (61/174) | 235 ms |
| **Leurres (marge 3) + distance (poids 4), seuil 0,60** | test | gps | **87 % (52/60)** | **10 % (17/174)** | 240 ms |
| Référence | test | ville | 68 % (41/60) | 29 % (35/120) | 205 ms |
| Leurres (marge 3) + distance (poids 4), seuil 0,60 | test | ville | 63 % (38/60) | 11 % (13/120) | 211 ms |

Avec le GPS, les 8 « mauvais monument » disparaissent et les faux positifs sur `AUCUN` passent de 53 à 17 sur 114.

À lire avec prudence :

- La liste des leurres a été choisie **après** avoir vu les erreurs de la référence : 6 des 10 photos `AUCUN` du test
  montrent un site de la liste (Bab Agnaou, El Badi, mausolée Mohammed V, Essaouira). La baisse des faux positifs est
  donc optimiste ; voir « monument non listé » plus bas pour une estimation plus prudente.
- 60 photos de monuments : une photo pèse 1,7 point, et l'écart 82 % / 87 % ne représente que 3 photos.
- Ce jeu a maintenant été regardé deux fois : pour un prochain réglage, prévoir de nouvelles photos de test.

## Réglages du 26/12/2026 (jeu de réglage, GPS simulé)

1. **Leurres** (`MONUMENTS_LEURRES`, `MARGE_LEURRES`), poids 0, seuil 0,60 :

   | Leurres | Reconnus | Faux positifs (`AUCUN`) |
   |---|---|---|
   | aucun | 53/58 | 193/400 |
   | 8 leurres, sans marge | 27/58 | 8/400 |
   | 8 leurres, marge 2 | 46/58 | 22/400 |
   | **8 leurres, marge 3** | **52/58** | **35/400** |
   | 8 leurres, marge 4 | 53/58 | 61/400 |

   Limiter les leurres à la ville des candidats n'apporte rien (53/58 mais 153/400 avec une marge de 3).
   **Monument non listé** : en retirant chaque leurre à tour de rôle (poids 4), ses photos donnent 24 % de faux positifs
   (69/284), contre 12 % s'il est listé et 68 % sans aucun leurre. Le nom renvoyé (`monumentProche`) n'est le bon
   qu'environ 6 fois sur 10 : à présenter comme une ressemblance, pas comme une identification.
2. **Poids de la distance** (`POIDS_PROXIMITE`), avec ces leurres :

   | Poids | 0 | 1 | 2 | 3 | **4** | 5 | 6 | 8 |
   |---|---|---|---|---|---|---|---|---|
   | Reconnus (/58) | 52 | 54 | 54 | 54 | **55** | 55 | 55 | 55 |
   | Mauvais monument | 2 | 2 | 1 | 0 | **0** | 0 | 0 | 0 |

   4 est le plus petit poids qui donne le meilleur résultat. Avec une position fausse de 500 m au plus : 53/58, toujours
   aucun mauvais monument.
3. **Seuil** (`SEUIL_VISION`) : 0,60 conservé. 0,50 reconnaît 57/58 mais donne 47 faux positifs au lieu de 35 ; 0,70 n'en
   donne que 25 mais descend à 52/58.

**Confusions** (jeu de test, GPS). Quaraouiyine / Bou Inania : plus aucune inversion, 4 photos de la Quaraouiyine sur 5
reconnues au lieu de 2. Tombeaux saadiens / Bahia : plus aucune inversion, mais 3 photos sur 5 reconnues (1 avant) ; les
2 autres, des vues du jardin, sont prises pour le palais El Badi et donnent « non reconnu ». Sans position GPS, la
distance ne joue pas et ces confusions restent.

## Conclusion

- Les réglages (leurres, marge, poids de la distance, seuil) ont été choisis sur le jeu de réglage seul, puis **figés avant
  la mesure du jeu de test**, faite une seule fois avec eux. Seule réserve : la liste des leurres s'inspire des erreurs de
  la référence, mesurée sur ce même jeu de test.
- **Tout réglage futur exige de nouvelles photos de test** : celles-ci ont déjà servi à deux mesures et ne donneraient plus
  un chiffre honnête. Elles peuvent rejoindre le jeu de réglage.
- `monumentProche` reste dans la réponse de service-ia, mais n'est pas affiché dans l'application : le nom n'est juste
  qu'environ 6 fois sur 10.

## Anciens résultats sur le jeu de réglage (13/12/2026, 40 photos, seuil 0,60)

| Candidats | Bien reconnus | Mauvais monument | Non reconnus | Faux monuments |
|---|---|---|---|---|
| Toute la ville, avant (noms français, sans classe « paysage ») | 19/30 | 4 | 7 | 7/60 |
| Toute la ville | 27/30 | 2 | 1 | 0/60 |
| Moins de 1 km (`--gps`) | 30/30 | 0 | 0 | 0/120 |

À lire avec prudence : avec `--gps`, 18 des 30 photos n'ont qu'un seul candidat (12 avec toute la ville), ce qui est un
cas facile. Les trois erreurs restantes sans GPS concernent le palais de la Bahia, dont deux intérieurs pris pour la
médersa Ben Youssef.
