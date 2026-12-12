package ma.pfa.tourisme.commun.erreur;

import org.springframework.http.HttpStatus;

/** Donnée refusée par une règle métier que la validation des DTO ne peut pas exprimer. */
public class RequeteInvalideException extends MetierException {

    public RequeteInvalideException(String message) {
        super(HttpStatus.BAD_REQUEST, "REQUETE_INVALIDE", message);
    }
}
