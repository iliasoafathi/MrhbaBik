package ma.pfa.tourisme.exploration.dto;

/** Monument proposé pour un choix manuel (EF-27) ; distance null quand la recherche part d'une ville. */
public record MonumentProcheDto(Long id, String nom, String ville, Integer distanceMetres,
                                StatutOuverture statutOuverture) {
}
