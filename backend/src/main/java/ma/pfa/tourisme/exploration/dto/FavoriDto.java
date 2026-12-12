package ma.pfa.tourisme.exploration.dto;

import java.time.LocalDateTime;
import ma.pfa.tourisme.exploration.entity.CategorieLieu;

/** Lieu favori d'un voyageur (EF-24), avec ses coordonnées pour la carte. */
public record FavoriDto(Long lieuId, String nom, CategorieLieu categorie, boolean monument, String adresse,
                        double latitude, double longitude, String horaires, StatutOuverture statutOuverture,
                        String ville, LocalDateTime dateAjout) {
}
