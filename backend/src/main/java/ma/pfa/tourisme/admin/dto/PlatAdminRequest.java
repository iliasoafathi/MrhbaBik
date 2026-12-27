package ma.pfa.tourisme.admin.dto;

import static ma.pfa.tourisme.admin.dto.Saisie.LIEN;
import static ma.pfa.tourisme.admin.dto.Saisie.LIEN_INVALIDE;
import static ma.pfa.tourisme.admin.dto.Saisie.OBLIGATOIRE;
import static ma.pfa.tourisme.admin.dto.Saisie.TEXTE_MAX;
import static ma.pfa.tourisme.admin.dto.Saisie.TROP_LONG;
import static ma.pfa.tourisme.admin.dto.Saisie.texte;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Plat créé ou modifié par l'administrateur (EF-31). */
public record PlatAdminRequest(
        @NotNull(message = OBLIGATOIRE) @Size(max = 100, message = TROP_LONG) String nom,
        @Size(max = TEXTE_MAX, message = TROP_LONG) String description,
        @Size(max = 255, message = TROP_LONG) @Pattern(regexp = LIEN, message = LIEN_INVALIDE) String imageUrl,
        @NotNull(message = OBLIGATOIRE) Long villeId) {

    public PlatAdminRequest {
        nom = texte(nom);
        description = texte(description);
        imageUrl = texte(imageUrl);
    }
}
