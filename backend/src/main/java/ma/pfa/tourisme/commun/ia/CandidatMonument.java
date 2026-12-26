package ma.pfa.tourisme.commun.ia;

import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.service.MonumentsProches.MonumentProche;

/**
 * Monument proposé au service IA, après filtrage GPS : {@code code} est le codeApiVision du monument,
 * {@code nom} de préférence son nom anglais, {@code distanceMetres} la distance au visiteur (null pour une recherche
 * par ville). service-ia s'en sert pour départager des monuments proches l'un de l'autre.
 */
public record CandidatMonument(String code, String nom, String ville, Integer distanceMetres) {

    public CandidatMonument(String code, String nom, String ville) {
        this(code, nom, ville, null);
    }

    /** Nom anglais si renseigné, sinon nom français. La ville est lue : à appeler dans une transaction. */
    public static CandidatMonument depuis(Monument monument) {
        return depuis(new MonumentProche(monument, null));
    }

    /** Comme {@link #depuis(Monument)}, avec la distance au visiteur. */
    public static CandidatMonument depuis(MonumentProche proche) {
        Monument monument = proche.monument();
        String nomAnglais = monument.getNomAnglais();
        return new CandidatMonument(
                monument.getCodeApiVision(),
                nomAnglais == null || nomAnglais.isBlank() ? monument.getNom() : nomAnglais.strip(),
                monument.getVille().getNom(),
                proche.distanceMetres());
    }
}
