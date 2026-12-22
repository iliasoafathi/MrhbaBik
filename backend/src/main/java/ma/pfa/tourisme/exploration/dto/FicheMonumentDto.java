package ma.pfa.tourisme.exploration.dto;

/** Fiche culturelle d'un monument (EF-27) ; statut ACCES_RESERVE = intérieur réservé aux musulmans. */
public record FicheMonumentDto(Long id, String nom, String ville, String adresse, double latitude, double longitude,
                               String histoire, String epoque, String styleArchitectural, String horaires,
                               StatutOuverture statutOuverture) {
}
