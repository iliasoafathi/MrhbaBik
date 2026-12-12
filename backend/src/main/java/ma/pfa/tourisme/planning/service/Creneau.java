package ma.pfa.tourisme.planning.service;

import java.util.Arrays;
import java.util.Optional;

/** Créneaux d'une journée d'itinéraire, dans l'ordre. Le libellé est stocké dans ActiviteProgrammee.creneau. */
public enum Creneau {
    MATIN("Matin", false),
    DEJEUNER("Déjeuner", true),
    APRES_MIDI("Après-midi", false),
    SOIR("Soir", true);

    private final String libelle;
    private final boolean repas;

    Creneau(String libelle, boolean repas) {
        this.libelle = libelle;
        this.repas = repas;
    }

    public String libelle() {
        return libelle;
    }

    public boolean repas() {
        return repas;
    }

    public static Optional<Creneau> depuisLibelle(String libelle) {
        return Arrays.stream(values()).filter(c -> c.libelle.equals(libelle)).findFirst();
    }
}
