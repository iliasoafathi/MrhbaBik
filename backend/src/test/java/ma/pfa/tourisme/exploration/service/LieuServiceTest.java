package ma.pfa.tourisme.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.dto.LieuProximiteDto;
import ma.pfa.tourisme.exploration.dto.StatutOuverture;
import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.LieuRepository.LieuProche;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class LieuServiceTest {

    @Mock
    private LieuRepository lieuRepository;
    @Mock
    private VilleRepository villeRepository;
    private LieuService lieuService;

    @BeforeEach
    void initialiser() {
        // Samedi 12 décembre 2026, 12 h à Casablanca (UTC+1)
        Clock horloge = Clock.fixed(Instant.parse("2026-12-12T11:00:00Z"), ZoneId.of("Africa/Casablanca"));
        lieuService = new LieuService(lieuRepository, villeRepository, horloge);
    }

    private static LieuProche lieu(String categorie, boolean monument, String horaires, double distance) {
        return new LieuProche() {
            public Long getId() { return 7L; }
            public String getNom() { return "Jardin Majorelle"; }
            public String getCategorie() { return categorie; }
            public boolean getMonument() { return monument; }
            public String getAdresse() { return null; }
            public double getLatitude() { return 31.64; }
            public double getLongitude() { return -8.0; }
            public String getHoraires() { return horaires; }
            public double getDistance() { return distance; }
        };
    }

    @Test
    void listeLesLieuxAvecDistanceArrondieEtStatut() {
        when(lieuRepository.trouverAProximite(31.63, -7.99, 2000, "JARDIN", false, PageRequest.of(0, 20)))
                .thenReturn(new PageImpl<>(List.of(lieu("JARDIN", false, "Mo-Su 08:00-18:00", 1234.6))));

        List<LieuProximiteDto> lieux = lieuService.aProximite(31.63, -7.99, null, 2000, "jardin", 0, 20).getContent();

        assertThat(lieux).singleElement().satisfies(l -> {
            assertThat(l.categorie()).isEqualTo(CategorieLieu.JARDIN);
            assertThat(l.distanceMetres()).isEqualTo(1235);
            assertThat(l.statutOuverture()).isEqualTo(StatutOuverture.OUVERT);
        });
    }

    @Test
    void leFiltreMonumentsPasseParLaJointure() {
        when(lieuRepository.trouverAProximite(anyDouble(), anyDouble(), anyDouble(), eq(null), eq(true), any()))
                .thenReturn(new PageImpl<>(List.of(lieu(null, true, "Réservée aux musulmans", 10))));

        LieuProximiteDto l = lieuService.aProximite(31.63, -7.99, null, 2000, "MONUMENT", 0, 20).getContent().get(0);

        assertThat(l.monument()).isTrue();
        assertThat(l.categorie()).isNull();
        assertThat(l.statutOuverture()).isEqualTo(StatutOuverture.ACCES_RESERVE);
    }

    @Test
    void sansPositionLeCentreDeLaVilleEstUtiliseEtLaTailleBornee() {
        Ville fes = new Ville();
        fes.setLatitude(34.03);
        fes.setLongitude(-5.0);
        when(villeRepository.findById(2L)).thenReturn(Optional.of(fes));
        when(lieuRepository.trouverAProximite(eq(34.03), eq(-5.0), eq(5000.0), eq(null), eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        lieuService.aProximite(null, null, 2L, 5000, null, -1, 1000);

        verify(lieuRepository).trouverAProximite(34.03, -5.0, 5000, null, false, PageRequest.of(0, LieuService.TAILLE_MAX));
    }

    @Test
    void refuseUneRequeteSansPositionNiVille() {
        assertThatThrownBy(() -> lieuService.aProximite(null, null, null, 2000, null, 0, 20))
                .isInstanceOf(RequeteInvalideException.class);
        verifyNoInteractions(lieuRepository);
    }

    @Test
    void refuseUnRayonHorsLimitesEtUneCategorieInconnue() {
        assertThatThrownBy(() -> lieuService.aProximite(31.6, -8.0, null, 60_000, null, 0, 20))
                .isInstanceOf(RequeteInvalideException.class);
        assertThatThrownBy(() -> lieuService.aProximite(31.6, -8.0, null, 2000, "PLAGE", 0, 20))
                .isInstanceOf(RequeteInvalideException.class).hasMessageContaining("PLAGE");
        assertThatThrownBy(() -> lieuService.aProximite(95.0, -8.0, null, 2000, null, 0, 20))
                .isInstanceOf(RequeteInvalideException.class);
    }

    @Test
    void uneVilleInconnueDonne404() {
        when(villeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> lieuService.aProximite(null, null, 99L, 2000, null, 0, 20))
                .isInstanceOf(RessourceIntrouvableException.class);
    }
}
