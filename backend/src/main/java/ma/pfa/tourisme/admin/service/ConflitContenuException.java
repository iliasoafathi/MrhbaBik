package ma.pfa.tourisme.admin.service;

import ma.pfa.tourisme.commun.erreur.MetierException;
import org.springframework.http.HttpStatus;

/** Opération d'administration refusée à cause de l'état actuel des données. */
public class ConflitContenuException extends MetierException {

    public ConflitContenuException(String code, String message) {
        super(HttpStatus.CONFLICT, code, message);
    }

    static ConflitContenuException lieuAvecAvis() {
        return new ConflitContenuException("LIEU_AVEC_AVIS",
                "Suppression impossible : ce lieu a des avis, que l'administrateur ne peut pas supprimer.");
    }

    static ConflitContenuException codeDejaUtilise() {
        return new ConflitContenuException("CODE_DEJA_UTILISE", "Ce code de reconnaissance est déjà utilisé.");
    }
}
