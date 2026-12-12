package ma.pfa.tourisme.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import ma.pfa.tourisme.exploration.dto.StatutOuverture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class HorairesTest {

    // Lundi 7 décembre 2026 ... dimanche 13 décembre 2026
    private static LocalDateTime le(int jour, int heure, int minute) {
        return LocalDateTime.of(2026, 12, jour, heure, minute);
    }

    @ParameterizedTest(name = "{0} le {1} à {2}h{3} : {4}")
    @CsvSource(delimiter = '|', value = {
            "Mo-Su 10:00-19:00                         | 9  | 10 | 0  | OUVERT",
            "Mo-Su 10:00-19:00                         | 9  | 19 | 0  | FERME",
            "Mo-Su 10:00-19:00                         | 9  | 9  | 59 | FERME",
            "24/7                                      | 13 | 3  | 0  | OUVERT",
            "We-Mo 10:00-18:00                         | 8  | 12 | 0  | FERME",
            "We-Mo 10:00-18:00                         | 7  | 12 | 0  | OUVERT",
            "We-Mo 10:00-18:00                         | 13 | 12 | 0  | OUVERT",
            "Mo-Th, Sa 09:00-19:00; Fr 15:00-19:00     | 11 | 10 | 0  | FERME",
            "Mo-Th, Sa 09:00-19:00; Fr 15:00-19:00     | 11 | 16 | 0  | OUVERT",
            "Mo-Th, Sa 09:00-19:00; Fr 15:00-19:00     | 12 | 10 | 0  | OUVERT",
            "Mo-Th, Sa 09:00-19:00; Fr 15:00-19:00     | 13 | 10 | 0  | FERME",
            "Mo-Fr 10:00-17:00, Sa-Su 10:00-15:00      | 12 | 16 | 0  | FERME",
            "Mo-Fr 10:00-17:00, Sa-Su 10:00-15:00      | 11 | 16 | 0  | OUVERT",
            "Mo-Su 12:00-15:00, 19:00-23:00            | 9  | 17 | 0  | FERME",
            "Mo-Su 12:00-15:00, 19:00-23:00            | 9  | 20 | 0  | OUVERT",
            "Mo-Su 12:00-15:00, 18:30-01:00            | 10 | 0  | 30 | OUVERT",
            "Mo-Su 12:00-15:00, 18:30-01:00            | 10 | 1  | 30 | FERME",
            "Mo-Su 14:00-00:00                         | 9  | 23 | 30 | OUVERT",
            "Mo-Su 12:00-24:00                         | 9  | 23 | 59 | OUVERT",
            "Mo-Su,PH 10:00-22:00                      | 9  | 11 | 0  | OUVERT",
            "07:00-23:00                               | 13 | 8  | 0  | OUVERT",
            "19:30+                                    | 9  | 21 | 0  | OUVERT",
            "19:30+                                    | 9  | 18 | 0  | FERME",
            "Mo-Fr 08:00-18:00; Sa-Su off              | 12 | 10 | 0  | FERME",
            "Mo-Fr 09:00-12:00; 14:00-18:00            | 13 | 15 | 0  | OUVERT",
            "Mo-Fr 09:00-12:00; 14:00-18:00            | 9  | 10 | 0  | FERME",
    })
    void calculeLeStatut(String horaires, int jour, int heure, int minute, StatutOuverture attendu) {
        assertThat(Horaires.statut(horaires, le(jour, heure, minute))).isEqualTo(attendu);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"Tous les jours 9h-17h", "Mo-Su 25:00-26:00", "sur rendez-vous", "Mo-Su"})
    void uneValeurIllisibleDonneInconnu(String horaires) {
        assertThat(Horaires.statut(horaires, le(9, 12, 0))).isEqualTo(StatutOuverture.INCONNU);
    }

    @ParameterizedTest
    @ValueSource(strings = {"Réservée aux musulmans", "Intérieur réservé aux musulmans ; vue depuis les portes",
            "Extérieur visible en permanence ; intérieur réservé aux musulmans"})
    void uneRegleDAccesNestPasUnHoraire(String horaires) {
        assertThat(Horaires.accesReserve(horaires)).isTrue();
        assertThat(Horaires.statut(horaires, le(9, 12, 0))).isEqualTo(StatutOuverture.ACCES_RESERVE);
    }

    @Test
    void desHorairesOrdinairesNeSontPasUneRegleDAcces() {
        assertThat(Horaires.accesReserve("Mo-Su 09:00-17:00")).isFalse();
        assertThat(Horaires.accesReserve(null)).isFalse();
    }
}
