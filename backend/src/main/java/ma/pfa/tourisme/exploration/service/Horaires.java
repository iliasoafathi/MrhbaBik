package ma.pfa.tourisme.exploration.service;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import ma.pfa.tourisme.exploration.dto.StatutOuverture;

/**
 * Lecture des horaires d'un lieu (sous-ensemble courant de la syntaxe opening_hours d'OpenStreetMap) :
 * {@code 24/7}, jours et plages de jours ({@code Mo-Th, Sa}, {@code We-Mo}), plages horaires multiples,
 * passage de minuit ({@code 18:30-01:00}), fin ouverte ({@code 19:30+}), {@code off}. Les jours fériés
 * ({@code PH}) sont ignorés. Toute valeur non reconnue donne {@link StatutOuverture#INCONNU}, jamais d'erreur.
 */
public final class Horaires {

    private static final int JOUR_MIN = 24 * 60;
    private static final Map<String, DayOfWeek> JOURS = Map.of(
            "mo", DayOfWeek.MONDAY, "tu", DayOfWeek.TUESDAY, "we", DayOfWeek.WEDNESDAY, "th", DayOfWeek.THURSDAY,
            "fr", DayOfWeek.FRIDAY, "sa", DayOfWeek.SATURDAY, "su", DayOfWeek.SUNDAY);
    private static final Pattern SELECTEUR_JOURS = Pattern.compile("(mo|tu|we|th|fr|sa|su)(?:-(mo|tu|we|th|fr|sa|su))?");
    private static final Pattern PLAGE = Pattern.compile("(\\d{1,2}):(\\d{2})(?:-(\\d{1,2}):(\\d{2})|(\\+))");

    private Horaires() {
    }

    /** Intérieur réservé aux musulmans : règle d'accès (visite de l'extérieur), pas un horaire. */
    public static boolean accesReserve(String horaires) {
        if (horaires == null) {
            return false;
        }
        String h = horaires.toLowerCase(Locale.ROOT);
        return h.contains("réservé") && h.contains("musulman");
    }

    public static StatutOuverture statut(String horaires, LocalDateTime maintenant) {
        if (horaires == null || horaires.isBlank()) {
            return StatutOuverture.INCONNU;
        }
        if (accesReserve(horaires)) {
            return StatutOuverture.ACCES_RESERVE;
        }
        Map<DayOfWeek, List<int[]>> semaine = lire(horaires.trim());
        if (semaine == null) {
            return StatutOuverture.INCONNU;
        }
        int minute = maintenant.getHour() * 60 + maintenant.getMinute();
        DayOfWeek jour = maintenant.getDayOfWeek();
        boolean ouvert = semaine.getOrDefault(jour, List.of()).stream()
                .anyMatch(p -> p[0] <= minute && minute < p[1])
                // Plage de la veille qui déborde après minuit (ex. 18:30-01:00)
                || semaine.getOrDefault(jour.minus(1), List.of()).stream()
                .anyMatch(p -> p[1] > JOUR_MIN && minute < p[1] - JOUR_MIN);
        return ouvert ? StatutOuverture.OUVERT : StatutOuverture.FERME;
    }

    /** Plages d'ouverture par jour (minutes depuis minuit), ou null si la valeur n'est pas reconnue. */
    private static Map<DayOfWeek, List<int[]>> lire(String horaires) {
        Map<DayOfWeek, List<int[]>> semaine = new EnumMap<>(DayOfWeek.class);
        if (horaires.equals("24/7")) {
            EnumSet.allOf(DayOfWeek.class).forEach(j -> semaine.put(j, List.of(new int[] {0, JOUR_MIN})));
            return semaine;
        }
        String[] jetons = horaires.toLowerCase(Locale.ROOT).replace(";", " ; ").replace(",", " , ").trim().split("\\s+");
        Set<DayOfWeek> jours = null;       // jours de la règle en cours ; null = aucun sélecteur (tous les jours)
        boolean lectureJours = false;      // en train de lire un sélecteur de jours
        boolean joursFeriesSeuls = false;  // règle limitée aux jours fériés : ignorée
        boolean plageLue = false;
        for (String jeton : jetons) {
            if (jeton.equals(";")) {
                // Nouvelle règle : sans sélecteur de jours, elle vaut pour tous les jours.
                jours = null;
                lectureJours = false;
                continue;
            }
            if (jeton.equals(",")) {
                continue;
            }
            Matcher j = SELECTEUR_JOURS.matcher(jeton);
            if (j.matches() || jeton.equals("ph")) {
                if (!lectureJours) {
                    jours = EnumSet.noneOf(DayOfWeek.class);
                    lectureJours = true;
                }
                if (j.matches()) {
                    ajouterJours(jours, j.group(1), j.group(2));
                }
                continue;
            }
            if (lectureJours || jours == null) {
                // Fin du sélecteur : la règle remplace les plages précédentes des jours concernés.
                if (jours == null) {
                    jours = EnumSet.allOf(DayOfWeek.class);
                }
                joursFeriesSeuls = jours.isEmpty();
                jours.forEach(d -> semaine.put(d, new ArrayList<>()));
                lectureJours = false;
            }
            if (jeton.equals("off") || jeton.equals("closed")) {
                plageLue = true;
                continue;
            }
            int[] plage = plage(jeton);
            if (plage == null) {
                return null;
            }
            plageLue = true;
            if (!joursFeriesSeuls) {
                jours.forEach(d -> semaine.get(d).add(plage));
            }
        }
        return plageLue ? semaine : null;
    }

    private static void ajouterJours(Set<DayOfWeek> jours, String debut, String fin) {
        DayOfWeek d = JOURS.get(debut);
        DayOfWeek f = fin == null ? d : JOURS.get(fin);
        jours.add(d);
        while (d != f) {   // plage pouvant passer par dimanche (ex. We-Mo)
            d = d.plus(1);
            jours.add(d);
        }
    }

    private static int[] plage(String jeton) {
        Matcher m = PLAGE.matcher(jeton);
        if (!m.matches()) {
            return null;
        }
        int debut = minutes(m.group(1), m.group(2));
        int fin = m.group(5) != null ? JOUR_MIN : minutes(m.group(3), m.group(4));
        if (debut < 0 || fin < 0 || debut >= JOUR_MIN) {
            return null;
        }
        if (fin <= debut) {
            fin += JOUR_MIN;   // passage de minuit
        }
        return new int[] {debut, fin};
    }

    private static int minutes(String heures, String minutes) {
        int h = Integer.parseInt(heures);
        int m = Integer.parseInt(minutes);
        return h > 24 || m > 59 || (h == 24 && m > 0) ? -1 : h * 60 + m;
    }
}
