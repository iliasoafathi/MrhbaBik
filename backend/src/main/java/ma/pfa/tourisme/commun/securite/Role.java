package ma.pfa.tourisme.commun.securite;

import ma.pfa.tourisme.compte.entity.Administrateur;
import ma.pfa.tourisme.compte.entity.Utilisateur;

/**
 * Rôle applicatif, déduit du type concret du compte (héritage Utilisateur → Voyageur / Administrateur) :
 * aucune colonne en base.
 */
public enum Role {
    VOYAGEUR, ADMIN;

    public static Role de(Utilisateur utilisateur) {
        return utilisateur instanceof Administrateur ? ADMIN : VOYAGEUR;
    }

    /** Autorité Spring Security correspondante, utilisée par {@code hasRole('...')}. */
    public String autorite() {
        return "ROLE_" + name();
    }
}
