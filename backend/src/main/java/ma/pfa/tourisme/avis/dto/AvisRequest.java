package ma.pfa.tourisme.avis.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Avis à publier ou à modifier (EF-29). Les espaces autour du texte ne comptent pas dans sa longueur. */
public record AvisRequest(
        @NotNull(message = "obligatoire")
        @Min(value = 1, message = "entre 1 et 5")
        @Max(value = 5, message = "entre 1 et 5")
        Integer note,

        @NotNull(message = "obligatoire")
        @Size(min = 10, max = 1000, message = "entre 10 et 1000 caractères")
        String texte) {

    public AvisRequest {
        texte = texte == null ? null : texte.strip();
    }
}
