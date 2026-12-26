package ma.pfa.tourisme.avis.dto;

/** Avis publié ou modifié, avec la note moyenne du lieu recalculée. */
public record AvisPublieDto(AvisDto avis, ResumeAvisDto resume) {
}
