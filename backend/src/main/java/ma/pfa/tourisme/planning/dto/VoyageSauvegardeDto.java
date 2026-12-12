package ma.pfa.tourisme.planning.dto;

import java.time.LocalDateTime;

/**
 * Voyage sauvegardé (EF-18, EF-19) : tout le programme en une seule réponse, pour la consultation hors-ligne.
 * {@code lienPartage} est null tant que le voyage n'a pas été partagé.
 */
public record VoyageSauvegardeDto(Long id, LocalDateTime dateCreation, boolean estPartage, String lienPartage,
                                  VoyageGenereDto programme) {
}
