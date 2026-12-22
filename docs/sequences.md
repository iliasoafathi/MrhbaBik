# Diagrammes de séquence

Flux réellement développés, à reporter dans le draw.io (voir `docs/ecarts-conception.md`, section 5).

## Reconnaître un monument (EF-25 à EF-27)

```mermaid
sequenceDiagram
    actor U as Visiteur ou Voyageur
    participant N as Scanner (navigateur)
    participant C as ReconnaissanceController
    participant S as ReconnaissanceService
    participant M as MonumentService
    participant IA as service-ia
    participant BD as PostgreSQL / PostGIS

    U->>N: prendrePhoto() ou importer
    N->>N: capturerImage() + compresserImage()
    N->>N: positionGPS()
    N-->>U: aperçu et lieu (ville à choisir si GPS refusé)
    U->>N: Identifier le monument
    N->>C: POST /api/reconnaissances (image, position ou ville)
    C->>S: reconnaitre(image, position)
    S->>S: vérifier format (JPEG, PNG, WebP) et taille (5 Mo)
    S->>M: rechercherMonumentsProches(position)
    M->>BD: monuments à moins de 1 km, sinon de la ville la plus proche
    BD-->>M: monuments
    M-->>S: candidats

    alt aucun candidat
        S-->>N: AUCUN_MONUMENT_PROCHE
        N-->>U: choisir une ville (recherche manuelle)
    else candidats trouvés
        S->>IA: POST /recognize (image, candidats)
        alt score ≥ seuil
            IA-->>S: codeMonument, scoreConfiance
            S->>S: identifier(codeMonument, candidats)
            opt Voyageur connecté
                S->>BD: enregistrerReconnaissance (sans la photo)
            end
            S->>M: versFiche(monument)
            S-->>N: RECONNU + fiche culturelle
            N-->>U: afficherFiche()
        else score < seuil ou classe négative
            IA-->>S: codeMonument null, scoreConfiance
            opt Voyageur connecté
                S->>BD: enregistrerReconnaissance (monument null, sans la photo)
            end
            S-->>N: NON_RECONNU + proposerCandidats()
            N-->>U: « Monument non reconnu » + suggestions
        else service arrêté ou trop lent
            IA--xS: erreur ou délai dépassé
            S-->>N: SERVICE_INDISPONIBLE + proposerCandidats()
            N-->>U: « Reconnaissance indisponible » + suggestions
        end
    end

    opt choix manuel
        U->>N: choisir un monument
        N->>M: GET /api/monuments/{id}
        M-->>N: getFicheMonument(id)
        N-->>U: afficherFiche()
    end
```

- **Compression dans le navigateur uniquement :** photo redressée, réduite à 1024 px et convertie en JPEG avant l'envoi.
  Le serveur contrôle le fichier mais ne le recompresse pas.
- **Aucune photo conservée :** `photoUrl` reste vide dans le MVP.
- **Seuil :** appliqué par service-ia seul ; le back-end considère qu'un `codeMonument` null signifie « non reconnu ».
- **Ville choisie :** tous ses monuments sont candidats, car certains sont à plus de 1 km de son centre.
- **Pas de transaction pendant l'appel à l'IA :** la connexion à la base n'est pas occupée pendant l'analyse.
- **Choix manuel :** il ouvre la fiche, mais la tentative enregistrée reste « non reconnue ».
