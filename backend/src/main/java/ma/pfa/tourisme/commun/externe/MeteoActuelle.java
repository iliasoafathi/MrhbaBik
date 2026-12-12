package ma.pfa.tourisme.commun.externe;

/** Météo actuelle renvoyée par Open-Meteo (valeurs brutes). */
public record MeteoActuelle(double temperature, int codeMeteo, double vent, boolean estJour) {
}
