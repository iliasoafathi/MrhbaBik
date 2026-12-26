package ma.pfa.tourisme.commun.ia;

import static org.assertj.core.api.Assertions.assertThat;

import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.service.MonumentsProches.MonumentProche;
import ma.pfa.tourisme.exploration.entity.Ville;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class CandidatMonumentTest {

    private static Monument tourHassan(String nomAnglais) {
        Ville rabat = new Ville();
        rabat.setNom("Rabat");
        Monument monument = new Monument();
        monument.setNom("Tour Hassan");
        monument.setNomAnglais(nomAnglais);
        monument.setCodeApiVision("TOUR_HASSAN");
        monument.setVille(rabat);
        return monument;
    }

    @Test
    void leNomAnglaisEstEnvoye() {
        assertThat(CandidatMonument.depuis(tourHassan("Hassan Tower")))
                .isEqualTo(new CandidatMonument("TOUR_HASSAN", "Hassan Tower", "Rabat", null));
    }

    @Test
    void laDistanceAuVisiteurEstEnvoyee() {
        assertThat(CandidatMonument.depuis(new MonumentProche(tourHassan("Hassan Tower"), 340)).distanceMetres())
                .isEqualTo(340);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void sansNomAnglaisLeNomFrancaisEstEnvoye(String nomAnglais) {
        assertThat(CandidatMonument.depuis(tourHassan(nomAnglais)).nom()).isEqualTo("Tour Hassan");
    }
}
