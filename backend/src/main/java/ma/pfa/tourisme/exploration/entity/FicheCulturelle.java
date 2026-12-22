package ma.pfa.tourisme.exploration.entity;

/** Contenu culturel d'un monument (EF-27) ; chaque valeur peut être null si elle n'est pas renseignée. */
public record FicheCulturelle(String histoire, String epoque, String styleArchitectural) {
}
