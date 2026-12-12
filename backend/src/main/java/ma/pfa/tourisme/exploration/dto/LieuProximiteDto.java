package ma.pfa.tourisme.exploration.dto;

import ma.pfa.tourisme.exploration.entity.CategorieLieu;

/** Lieu à proximité (EF-20) : distance en mètres et statut d'ouverture calculé à l'instant de la requête. */
public record LieuProximiteDto(Long id, String nom, CategorieLieu categorie, boolean monument, String adresse,
                               double latitude, double longitude, int distanceMetres, String horaires,
                               StatutOuverture statutOuverture) {
}
