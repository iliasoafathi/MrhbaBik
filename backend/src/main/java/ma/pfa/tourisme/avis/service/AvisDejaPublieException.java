package ma.pfa.tourisme.avis.service;

import ma.pfa.tourisme.commun.erreur.MetierException;
import org.springframework.http.HttpStatus;

public class AvisDejaPublieException extends MetierException {

    public AvisDejaPublieException() {
        super(HttpStatus.CONFLICT, "AVIS_DEJA_PUBLIE",
                "Vous avez déjà publié un avis sur ce lieu. Vous pouvez le modifier ou le supprimer.");
    }
}
