package ma.pfa.tourisme.tableaubord.dto;

/**
 * Météo locale (EF-07). {@code disponible = false} : Open-Meteo n'a pas répondu, les autres champs sont null.
 * {@code source} et {@code sourceUrl} : attribution CC BY 4.0 à afficher dans l'interface.
 */
public record MeteoDto(
        boolean disponible,
        Double temperature,
        Integer codeMeteo,
        String libelle,
        String icone,
        Double vent,
        Boolean estJour,
        String source,
        String sourceUrl) {

    public static final String SOURCE = "Open-Meteo (CC BY 4.0)";
    public static final String SOURCE_URL = "https://open-meteo.com/";

    public static MeteoDto indisponible() {
        return new MeteoDto(false, null, null, null, null, null, null, SOURCE, SOURCE_URL);
    }
}
