package ma.pfa.tourisme.admin.dto;

import static ma.pfa.tourisme.admin.dto.Saisie.OBLIGATOIRE;
import static ma.pfa.tourisme.admin.dto.Saisie.TEXTE_MAX;
import static ma.pfa.tourisme.admin.dto.Saisie.TROP_LONG;
import static ma.pfa.tourisme.admin.dto.Saisie.texte;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** Événement culturel créé ou modifié par l'administrateur (EF-31) ; ville facultative. */
public record EvenementAdminRequest(
        @NotNull(message = OBLIGATOIRE) @Size(max = 150, message = TROP_LONG) String titre,
        @Size(max = TEXTE_MAX, message = TROP_LONG) String description,
        @NotNull(message = OBLIGATOIRE) LocalDate dateDebut,
        LocalDate dateFin,
        Long villeId) {

    public EvenementAdminRequest {
        titre = texte(titre);
        description = texte(description);
    }
}
