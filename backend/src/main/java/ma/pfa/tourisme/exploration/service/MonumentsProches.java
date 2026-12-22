package ma.pfa.tourisme.exploration.service;

import java.util.List;
import ma.pfa.tourisme.exploration.entity.Monument;

/** Monuments autour d'une position ou d'une ville, du plus proche au plus éloigné. */
public record MonumentsProches(List<MonumentProche> liste) {

    /** Distance en mètres ; null quand la recherche part d'une ville et non d'une position. */
    public record MonumentProche(Monument monument, Integer distanceMetres) {
    }

    public List<Monument> monuments() {
        return liste.stream().map(MonumentProche::monument).toList();
    }

    public boolean estVide() {
        return liste.isEmpty();
    }
}
