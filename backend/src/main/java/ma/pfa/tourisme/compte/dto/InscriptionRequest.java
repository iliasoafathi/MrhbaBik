package ma.pfa.tourisme.compte.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ma.pfa.tourisme.commun.entity.Devise;

public record InscriptionRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 255) String email,
        // BCrypt ignore au-delà de 72 octets.
        @NotBlank @Size(min = 8, max = 72) String motDePasse,
        @Size(max = 10) String langue,
        Devise devisePreferee) {
}
