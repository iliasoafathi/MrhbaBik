package ma.pfa.tourisme.tableaubord.dto;

import ma.pfa.tourisme.exploration.entity.TypeService;

/** Service voyageur (EF-09) : la réservation se fait chez le partenaire via {@code lienExterne}. */
public record ServiceVoyageurDto(Long id, String nom, TypeService type, String lienExterne, String partenaire) {
}
