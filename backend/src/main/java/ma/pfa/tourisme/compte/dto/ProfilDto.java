package ma.pfa.tourisme.compte.dto;

import java.time.LocalDateTime;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.securite.Role;
import ma.pfa.tourisme.compte.entity.Utilisateur;
import ma.pfa.tourisme.compte.entity.Voyageur;

/** Profil renvoyé au client ; {@code langue} et {@code devisePreferee} sont nulles pour un administrateur. */
public record ProfilDto(
        Long id,
        String nom,
        String prenom,
        String email,
        Role role,
        LocalDateTime dateInscription,
        String langue,
        Devise devisePreferee) {

    public static ProfilDto de(Utilisateur u) {
        String langue = u instanceof Voyageur v ? v.getLangue() : null;
        Devise devise = u instanceof Voyageur v ? v.getDevisePreferee() : null;
        return new ProfilDto(u.getId(), u.getNom(), u.getPrenom(), u.getEmail(), Role.de(u),
                u.getDateInscription(), langue, devise);
    }
}
