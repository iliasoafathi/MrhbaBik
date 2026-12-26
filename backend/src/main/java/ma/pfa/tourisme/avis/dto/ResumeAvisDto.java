package ma.pfa.tourisme.avis.dto;

/** Note moyenne (null sans avis) et nombre d'avis d'un lieu. */
public record ResumeAvisDto(Double noteMoyenne, long nombreAvis) {
}
