package ma.pfa.tourisme.tableaubord.dto;

import java.util.List;

/** Activité suggérée selon la météo (EF-08), avec quelques lieux de la ville la plus proche. */
public record SuggestionDto(String code, String titre, String description, String icone, List<LieuSuggereDto> lieux) {
}
