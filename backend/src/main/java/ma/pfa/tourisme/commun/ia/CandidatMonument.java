package ma.pfa.tourisme.commun.ia;

/** Monument proposé au service IA, après filtrage GPS : {@code code} est le codeApiVision du monument. */
public record CandidatMonument(String code, String nom, String ville) {
}
