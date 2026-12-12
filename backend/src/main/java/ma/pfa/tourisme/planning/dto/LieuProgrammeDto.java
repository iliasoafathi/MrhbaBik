package ma.pfa.tourisme.planning.dto;

import ma.pfa.tourisme.exploration.entity.CategorieLieu;

/** Lieu d'une activité programmée. {@code categorie} null et {@code monument} true : monument. */
public record LieuProgrammeDto(Long id, String nom, CategorieLieu categorie, boolean monument, String adresse,
                               String horaires, double latitude, double longitude) {
}
