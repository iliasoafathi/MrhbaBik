package ma.pfa.tourisme.reconnaissance.dto;

/** Issue d'une reconnaissance (EF-26, EF-27). */
public enum StatutReconnaissance {
    RECONNU,
    /** Score sous le seuil de service-ia, ou photo sans monument. */
    NON_RECONNU,
    /** Aucun monument connu autour de la position : l'IA n'est pas appelée. */
    AUCUN_MONUMENT_PROCHE,
    /** service-ia arrêté, trop lent ou en erreur (ENF-11). */
    SERVICE_INDISPONIBLE
}
