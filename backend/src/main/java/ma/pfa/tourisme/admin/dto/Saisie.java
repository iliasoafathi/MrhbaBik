package ma.pfa.tourisme.admin.dto;

/** Normalisation des textes saisis par l'administrateur. */
final class Saisie {

    static final String OBLIGATOIRE = "obligatoire";
    static final String TROP_LONG = "{max} caractères au maximum";
    static final String LIEN = "(?i)https?://[^\\s/]+\\S*";
    static final String LIEN_INVALIDE = "adresse commençant par http:// ou https://";
    static final int TEXTE_MAX = 5000;

    private Saisie() {
    }

    /** Sans espaces autour ; null si vide. */
    static String texte(String valeur) {
        if (valeur == null) {
            return null;
        }
        String propre = valeur.strip();
        return propre.isEmpty() ? null : propre;
    }
}
