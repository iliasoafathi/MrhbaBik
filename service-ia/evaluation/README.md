# Évaluation de la reconnaissance de monuments

## Deux jeux de photos, deux usages

| Jeu | Contenu | Usage |
|---|---|---|
| **Réglage** | 40 photos de Wikimedia Commons : 6 pour chacun des 5 monuments KOUTOUBIA, HASSAN_II, TOUR_HASSAN, BAB_MANSOUR et PALAIS_BAHIA, et 10 sans monument | Choisir le seuil, les noms anglais et les classes négatives |
| **Test** | Photos personnelles, à constituer (dont selfies et intérieurs) | **Chiffres finaux du rapport** |

Le jeu de réglage a servi à faire les choix : ses résultats sont donc optimistes et ne doivent pas être présentés comme
la précision de l'application. Le jeu de test ne doit servir qu'à mesurer : si un réglage est modifié après l'avoir
regardé, il devient un jeu de réglage et il faut d'autres photos.

Les photos ne sont pas commitées. Le jeu de réglage est dans `photos/`, avec l'auteur, la licence et l'URL de chaque
photo dans `photos/sources.csv`. Garder le jeu de test dans un autre dossier, par exemple `photos/test/` (ignoré par
Git lui aussi), avec les mêmes sous-dossiers : `<CODE>/`, `SELFIE_<CODE>/`, `AUCUN/`.

## Lancer (depuis `service-ia/`, service démarré)

```powershell
.venv\Scripts\python evaluation/evaluer_reconnaissance.py          # candidats : toute la ville
.venv\Scripts\python evaluation/evaluer_reconnaissance.py --gps    # candidats : moins de 1 km, comme l'application
# jeu de test
.venv\Scripts\python evaluation/evaluer_reconnaissance.py --gps --photos evaluation/photos/test --sortie evaluation/resultats/test_gps.csv
```

`--gps` suppose que le visiteur est à l'emplacement exact du monument ; `--rayon` change la distance (en km).
`monuments.json` recopie les noms et coordonnées de la base (migrations V6 et V11) ; un test vérifie qu'ils concordent.

## Résultats sur le jeu de réglage (13/12/2026, seuil 0,60)

| Candidats | Bien reconnus | Mauvais monument | Non reconnus | Faux monuments |
|---|---|---|---|---|
| Toute la ville, avant (noms français, sans classe « paysage ») | 19/30 | 4 | 7 | 7/60 |
| Toute la ville | 27/30 | 2 | 1 | 0/60 |
| Moins de 1 km (`--gps`) | 30/30 | 0 | 0 | 0/120 |

À lire avec prudence : avec `--gps`, 18 des 30 photos n'ont qu'un seul candidat (12 avec toute la ville), ce qui est un
cas facile. Les trois erreurs restantes sans GPS concernent le palais de la Bahia, dont deux intérieurs pris pour la
médersa Ben Youssef. Aucun selfie n'a encore été évalué.
