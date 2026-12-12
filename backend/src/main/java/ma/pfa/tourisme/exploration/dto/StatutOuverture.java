package ma.pfa.tourisme.exploration.dto;

/** Statut d'ouverture d'un lieu, calculé à partir de ses horaires (non stocké). */
public enum StatutOuverture {
    OUVERT,
    FERME,
    /** Horaires absents ou illisibles. */
    INCONNU,
    /** Intérieur réservé aux musulmans : règle d'accès, visite de l'extérieur uniquement. */
    ACCES_RESERVE
}
