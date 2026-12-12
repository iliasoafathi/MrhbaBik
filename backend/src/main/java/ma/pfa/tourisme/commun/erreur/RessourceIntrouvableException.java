package ma.pfa.tourisme.commun.erreur;

import org.springframework.http.HttpStatus;

public class RessourceIntrouvableException extends MetierException {

    public RessourceIntrouvableException(String message) {
        super(HttpStatus.NOT_FOUND, "RESSOURCE_INTROUVABLE", message);
    }
}
