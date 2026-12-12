package ma.pfa.tourisme.compte.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ma.pfa.tourisme.commun.entity.Devise;

/** L'email et le mot de passe ne sont pas modifiables (hors MVP). Langue et devise : voyageur uniquement. */
public record ModificationProfilRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @Size(max = 10) String langue,
        Devise devisePreferee) {
}
