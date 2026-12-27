package ma.pfa.tourisme.admin.dto;

import static ma.pfa.tourisme.admin.dto.Saisie.OBLIGATOIRE;
import static ma.pfa.tourisme.admin.dto.Saisie.TROP_LONG;
import static ma.pfa.tourisme.admin.dto.Saisie.texte;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.pfa.tourisme.exploration.entity.CategorieLieu;

/** Lieu (hors monument) créé ou modifié par l'administrateur (EF-31). */
public record LieuAdminRequest(
        @NotNull(message = OBLIGATOIRE) @Size(max = 150, message = TROP_LONG) String nom,
        @NotNull(message = OBLIGATOIRE) CategorieLieu categorie,
        @Size(max = 255, message = TROP_LONG) String adresse,
        @NotNull(message = OBLIGATOIRE) @DecimalMin("-90") @DecimalMax("90") Double latitude,
        @NotNull(message = OBLIGATOIRE) @DecimalMin("-180") @DecimalMax("180") Double longitude,
        @Size(max = 255, message = TROP_LONG) String horaires,
        @NotNull(message = OBLIGATOIRE) Long villeId) {

    public LieuAdminRequest {
        nom = texte(nom);
        adresse = texte(adresse);
        horaires = texte(horaires);
    }
}
