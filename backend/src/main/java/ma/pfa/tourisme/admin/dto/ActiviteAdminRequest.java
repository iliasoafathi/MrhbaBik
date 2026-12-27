package ma.pfa.tourisme.admin.dto;

import static ma.pfa.tourisme.admin.dto.Saisie.LIEN;
import static ma.pfa.tourisme.admin.dto.Saisie.LIEN_INVALIDE;
import static ma.pfa.tourisme.admin.dto.Saisie.OBLIGATOIRE;
import static ma.pfa.tourisme.admin.dto.Saisie.TEXTE_MAX;
import static ma.pfa.tourisme.admin.dto.Saisie.TROP_LONG;
import static ma.pfa.tourisme.admin.dto.Saisie.texte;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.exploration.entity.TypeActivite;

/** Activité créée ou modifiée par l'administrateur (EF-31). */
public record ActiviteAdminRequest(
        @NotNull(message = OBLIGATOIRE) @Size(max = 150, message = TROP_LONG) String titre,
        @NotNull(message = OBLIGATOIRE) TypeActivite type,
        @Size(max = TEXTE_MAX, message = TROP_LONG) String description,
        @NotNull(message = OBLIGATOIRE) @PositiveOrZero(message = "positif ou nul") @DecimalMax("1000000")
        Double prix,
        @NotNull(message = OBLIGATOIRE) Devise devise,
        @NotNull(message = OBLIGATOIRE) @Size(max = 255, message = TROP_LONG)
        @Pattern(regexp = LIEN, message = LIEN_INVALIDE) String lienReservation,
        @NotNull(message = OBLIGATOIRE) Long villeId,
        @NotNull(message = OBLIGATOIRE) Long partenaireId) {

    public ActiviteAdminRequest {
        titre = texte(titre);
        description = texte(description);
        lienReservation = texte(lienReservation);
    }
}
