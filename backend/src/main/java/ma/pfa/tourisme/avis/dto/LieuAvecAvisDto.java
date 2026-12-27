package ma.pfa.tourisme.avis.dto;

/** Lieu ou monument ayant reçu des avis. */
public record LieuAvecAvisDto(Long id, String nom, String ville, Long nombreAvis) {
}
