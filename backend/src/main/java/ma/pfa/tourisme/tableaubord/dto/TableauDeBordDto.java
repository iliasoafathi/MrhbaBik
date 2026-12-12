package ma.pfa.tourisme.tableaubord.dto;

import ma.pfa.tourisme.exploration.dto.VilleDto;
import java.util.List;

/**
 * Accueil contextualisé (EF-06 à EF-08). {@code positionParDefaut = true} : aucune position fournie,
 * contexte de la ville par défaut. {@code distanceKm} : distance à la ville la plus proche (null par défaut).
 */
public record TableauDeBordDto(
        VilleDto ville,
        Double distanceKm,
        boolean positionParDefaut,
        MeteoDto meteo,
        String raisonSuggestions,
        List<SuggestionDto> suggestions) {
}
