package ma.pfa.tourisme.commun.ia;

import java.util.List;
import java.util.Optional;

/**
 * Accès au micro-service IA. Aucune méthode ne lève d'exception : un Optional vide signifie
 * « service indisponible » (ENF-11), à l'appelant d'afficher un message clair.
 */
public interface ServiceIa {

    /**
     * Reconnaît un monument parmi les candidats. Sans candidat, le résultat est « non reconnu »
     * (codeMonument null) : ce n'est pas une panne.
     */
    Optional<ResultatReconnaissance> reconnaitre(byte[] image, List<CandidatMonument> candidats);

    Optional<ResultatSentiment> analyserSentiment(String texte);
}
