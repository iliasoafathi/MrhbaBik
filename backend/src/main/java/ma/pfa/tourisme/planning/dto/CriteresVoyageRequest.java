package ma.pfa.tourisme.planning.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Set;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.planning.entity.Standing;
import ma.pfa.tourisme.planning.entity.Thematique;
import ma.pfa.tourisme.planning.entity.TypeCompagnon;

/**
 * Critères du parcours en 3 étapes (EF-12 à EF-14). Les étapes sont ordonnées ; le budget est saisi
 * dans la devise choisie, sans conversion.
 */
public record CriteresVoyageRequest(
        @NotNull Long destinationPrincipaleId,
        @Size(max = 13) List<@NotNull Long> etapeIds,
        @NotNull @Min(1) @Max(14) Integer dureeJours,
        @NotNull Devise devise,
        @NotNull Standing standing,
        @NotNull TypeCompagnon compagnons,
        @NotEmpty Set<@NotNull Thematique> thematiques,
        @NotNull @Positive @DecimalMax("100000000") Double budgetGlobal) {

    public List<Long> etapes() {
        return etapeIds == null ? List.of() : etapeIds;
    }
}
