package ma.pfa.tourisme.avis.service;

import ma.pfa.tourisme.commun.erreur.MetierException;
import org.springframework.http.HttpStatus;

/** EF-30 : seul l'auteur modifie ou supprime son avis. */
public class AvisAutruiException extends MetierException {

    public AvisAutruiException() {
        super(HttpStatus.FORBIDDEN, "ACCES_REFUSE", "Vous ne pouvez modifier ou supprimer que vos propres avis.");
    }
}
