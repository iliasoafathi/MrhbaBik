package ma.pfa.tourisme.compte.service;

import ma.pfa.tourisme.commun.erreur.MetierException;
import org.springframework.http.HttpStatus;

public class EmailDejaUtiliseException extends MetierException {

    public EmailDejaUtiliseException() {
        super(HttpStatus.CONFLICT, "EMAIL_DEJA_UTILISE", "Un compte existe déjà avec cet email.");
    }
}
