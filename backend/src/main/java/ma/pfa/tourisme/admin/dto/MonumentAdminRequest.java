package ma.pfa.tourisme.admin.dto;

import static ma.pfa.tourisme.admin.dto.Saisie.OBLIGATOIRE;
import static ma.pfa.tourisme.admin.dto.Saisie.TEXTE_MAX;
import static ma.pfa.tourisme.admin.dto.Saisie.TROP_LONG;
import static ma.pfa.tourisme.admin.dto.Saisie.texte;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Locale;

/** Monument créé ou modifié par l'administrateur (EF-31). Un monument n'a pas de catégorie. */
public record MonumentAdminRequest(
        @NotNull(message = OBLIGATOIRE) @Size(max = 150, message = TROP_LONG) String nom,
        @Size(max = 255, message = TROP_LONG) String adresse,
        @NotNull(message = OBLIGATOIRE) @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull(message = OBLIGATOIRE) @DecimalMin("-180") @DecimalMax("180") Double longitude,
        @Size(max = 255, message = TROP_LONG) String horaires,
        @NotNull(message = OBLIGATOIRE) Long villeId,
        @Size(max = TEXTE_MAX, message = TROP_LONG) String histoire,
        @Size(max = 100, message = TROP_LONG) String epoque,
        @Size(max = 100, message = TROP_LONG) String styleArchitectural,
        @NotNull(message = OBLIGATOIRE) @Size(max = 50, message = TROP_LONG)
        @Pattern(regexp = "[A-Z0-9_]+", message = "lettres sans accent, chiffres et _ uniquement")
        String codeApiVision,
        @Size(max = 150, message = TROP_LONG) String nomAnglais) {

    public MonumentAdminRequest {
        nom = texte(nom);
        adresse = texte(adresse);
        horaires = texte(horaires);
        histoire = texte(histoire);
        epoque = texte(epoque);
        styleArchitectural = texte(styleArchitectural);
        codeApiVision = texte(codeApiVision);
        codeApiVision = codeApiVision == null ? null : codeApiVision.toUpperCase(Locale.ROOT);
        nomAnglais = texte(nomAnglais);
    }
}
