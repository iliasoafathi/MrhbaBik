package ma.pfa.tourisme.planning.dto;

import java.util.List;
import java.util.Set;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.exploration.dto.VilleDto;
import ma.pfa.tourisme.planning.entity.Standing;
import ma.pfa.tourisme.planning.entity.Thematique;
import ma.pfa.tourisme.planning.entity.TypeCompagnon;

/** Voyage généré, non sauvegardé (EF-15 à EF-17). */
public record VoyageGenereDto(
        String titre,
        int dureeJours,
        Devise devise,
        Standing standing,
        TypeCompagnon compagnons,
        Set<Thematique> thematiques,
        VilleDto destinationPrincipale,
        List<VilleDto> etapes,
        BudgetDto budget,
        List<JourItineraireDto> jours,
        List<PlatDto> plats) {
}
