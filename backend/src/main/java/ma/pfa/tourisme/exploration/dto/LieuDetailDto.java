package ma.pfa.tourisme.exploration.dto;

import ma.pfa.tourisme.exploration.entity.CategorieLieu;

/** Détail d'un lieu (Explorer) ; ses avis sont lus à part. */
public record LieuDetailDto(Long id, String nom, CategorieLieu categorie, boolean monument, String adresse,
                            String ville, double latitude, double longitude, String horaires,
                            StatutOuverture statutOuverture) {
}
