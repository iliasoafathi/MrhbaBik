package ma.pfa.tourisme.compte.service;

import ma.pfa.tourisme.commun.erreur.MetierException;
import org.springframework.http.HttpStatus;

/** Même message que l'email soit inconnu ou le mot de passe faux, pour ne pas révéler les comptes existants. */
public class IdentifiantsInvalidesException extends MetierException {

    public IdentifiantsInvalidesException() {
        super(HttpStatus.UNAUTHORIZED, "IDENTIFIANTS_INVALIDES", "Email ou mot de passe incorrect.");
    }
}
