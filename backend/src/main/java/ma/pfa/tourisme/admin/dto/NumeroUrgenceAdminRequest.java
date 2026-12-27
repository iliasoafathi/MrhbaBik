package ma.pfa.tourisme.admin.dto;

import static ma.pfa.tourisme.admin.dto.Saisie.OBLIGATOIRE;
import static ma.pfa.tourisme.admin.dto.Saisie.TROP_LONG;
import static ma.pfa.tourisme.admin.dto.Saisie.texte;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Numéro d'urgence créé ou modifié par l'administrateur (EF-31) ; sans ville, il est national. */
public record NumeroUrgenceAdminRequest(
        @NotNull(message = OBLIGATOIRE) @Size(max = 100, message = TROP_LONG) String service,
        @NotNull(message = OBLIGATOIRE) @Size(max = 20, message = TROP_LONG)
        @Pattern(regexp = "\\+?[0-9][0-9 .-]*", message = "numéro de téléphone invalide") String numero,
        Long villeId) {

    public NumeroUrgenceAdminRequest {
        service = texte(service);
        numero = texte(numero);
    }
}
