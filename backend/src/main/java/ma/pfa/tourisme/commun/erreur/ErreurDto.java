package ma.pfa.tourisme.commun.erreur;

/** Corps JSON de toute réponse d'erreur de l'API : {@code {code, message}}. */
public record ErreurDto(String code, String message) {
}
