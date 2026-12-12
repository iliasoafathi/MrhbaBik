package ma.pfa.tourisme.tableaubord.service;

/** Codes météo WMO d'Open-Meteo regroupés en conditions lisibles (libellé, icône Material Symbols). */
public enum ConditionMeteo {

    DEGAGE("Ciel dégagé", "sunny", "clear_night", false),
    PEU_NUAGEUX("Peu nuageux", "partly_cloudy_day", "partly_cloudy_night", false),
    COUVERT("Couvert", "cloud", "cloud", false),
    BROUILLARD("Brouillard", "foggy", "foggy", false),
    BRUINE("Bruine", "rainy_light", "rainy_light", true),
    PLUIE("Pluie", "rainy", "rainy", true),
    NEIGE("Neige", "weather_snowy", "weather_snowy", true),
    ORAGE("Orage", "thunderstorm", "thunderstorm", true),
    INCONNU("Conditions variables", "cloud", "cloud", false);

    private final String libelle;
    private final String iconeJour;
    private final String iconeNuit;
    private final boolean intemperie;

    ConditionMeteo(String libelle, String iconeJour, String iconeNuit, boolean intemperie) {
        this.libelle = libelle;
        this.iconeJour = iconeJour;
        this.iconeNuit = iconeNuit;
        this.intemperie = intemperie;
    }

    public static ConditionMeteo depuisCode(int code) {
        return switch (code) {
            case 0 -> DEGAGE;
            case 1, 2 -> PEU_NUAGEUX;
            case 3 -> COUVERT;
            case 45, 48 -> BROUILLARD;
            case 51, 53, 55, 56, 57 -> BRUINE;
            case 61, 63, 65, 66, 67, 80, 81, 82 -> PLUIE;
            case 71, 73, 75, 77, 85, 86 -> NEIGE;
            case 95, 96, 99 -> ORAGE;
            default -> INCONNU;
        };
    }

    public String libelle() {
        return libelle;
    }

    public String icone(boolean estJour) {
        return estJour ? iconeJour : iconeNuit;
    }

    /** Pluie, neige ou orage : privilégier les activités à l'abri. */
    public boolean intemperie() {
        return intemperie;
    }
}
