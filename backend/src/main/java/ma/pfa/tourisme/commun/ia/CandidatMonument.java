package ma.pfa.tourisme.commun.ia;

import ma.pfa.tourisme.exploration.entity.Monument;

/**
 * Monument proposé au service IA, après filtrage GPS : {@code code} est le codeApiVision du monument,
 * {@code nom} de préférence son nom anglais.
 */
public record CandidatMonument(String code, String nom, String ville) {

    /** Nom anglais si renseigné, sinon nom français. La ville est lue : à appeler dans une transaction. */
    public static CandidatMonument depuis(Monument monument) {
        String nomAnglais = monument.getNomAnglais();
        return new CandidatMonument(
                monument.getCodeApiVision(),
                nomAnglais == null || nomAnglais.isBlank() ? monument.getNom() : nomAnglais.strip(),
                monument.getVille().getNom());
    }
}
