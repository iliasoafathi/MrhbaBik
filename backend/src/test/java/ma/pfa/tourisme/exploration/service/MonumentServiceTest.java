package ma.pfa.tourisme.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.dto.FicheMonumentDto;
import ma.pfa.tourisme.exploration.dto.MonumentProcheDto;
import ma.pfa.tourisme.exploration.dto.StatutOuverture;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.LieuRepository.LieuProche;
import ma.pfa.tourisme.exploration.repository.MonumentRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;

@ExtendWith(MockitoExtension.class)
class MonumentServiceTest {

    private static final double LAT = 31.6237;
    private static final double LON = -7.9936;

    @Mock
    private MonumentRepository monumentRepository;
    @Mock
    private LieuRepository lieuRepository;
    @Mock
    private VilleRepository villeRepository;
    private MonumentService service;

    private final Ville marrakech = ville(1L, "Marrakech", 31.6295, -7.9811);
    private final Monument koutoubia = monument(10L, "Mosquée Koutoubia", 31.6237, -7.9936,
            "Extérieur visible en permanence ; intérieur réservé aux musulmans");
    private final Monument tombeaux = monument(11L, "Tombeaux saadiens", 31.6173, -7.9886, "Mo-Su 09:00-17:00");

    @BeforeEach
    void initialiser() {
        Clock horloge = Clock.fixed(Instant.parse("2026-12-12T11:00:00Z"), ZoneId.of("Africa/Casablanca"));
        service = new MonumentService(monumentRepository, lieuRepository, villeRepository, horloge);
    }

    private static Ville ville(Long id, String nom, double lat, double lon) {
        Ville v = new Ville();
        v.setId(id);
        v.setNom(nom);
        v.setLatitude(lat);
        v.setLongitude(lon);
        return v;
    }

    private Monument monument(Long id, String nom, double lat, double lon, String horaires) {
        Monument m = new Monument();
        m.setId(id);
        m.setNom(nom);
        m.setLatitude(lat);
        m.setLongitude(lon);
        m.setHoraires(horaires);
        m.setVille(marrakech);
        return m;
    }

    private void dansLeRayon(Long... ids) {
        List<LieuProche> lieux = Arrays.stream(ids).map(id -> {
            LieuProche l = mock(LieuProche.class);
            when(l.getId()).thenReturn(id);
            return l;
        }).toList();
        when(lieuRepository.trouverAProximite(anyDouble(), anyDouble(), eq(1000.0), isNull(), eq(true), any()))
                .thenReturn(new PageImpl<>(lieux));
    }

    @Test
    void lesMonumentsDuRayonSontTriesParDistance() {
        dansLeRayon(11L, 10L);
        when(monumentRepository.findAvecVilleByIdIn(List.of(11L, 10L))).thenReturn(List.of(tombeaux, koutoubia));

        List<MonumentProcheDto> dtos = service.versDtos(service.rechercherMonumentsProches(LAT, LON, null));

        assertThat(dtos).extracting(MonumentProcheDto::id).containsExactly(10L, 11L);
        assertThat(dtos.get(0).distanceMetres()).isZero();
        assertThat(dtos.get(1).distanceMetres()).isBetween(850, 860);
        verifyNoInteractions(villeRepository);
    }

    @Test
    void sansMonumentDansLeRayonLaRechercheSElargitALaVilleLaPlusProche() {
        dansLeRayon();
        when(villeRepository.trouverLaPlusProche(31.70, -8.0)).thenReturn(Optional.of(marrakech));
        when(monumentRepository.findAvecVilleByVilleIdOrderByNomAsc(eq(1L), any()))
                .thenReturn(List.of(tombeaux, koutoubia));

        MonumentsProches proches = service.rechercherMonumentsProches(31.70, -8.0, null);

        assertThat(proches.monuments()).containsExactly(koutoubia, tombeaux);
        assertThat(proches.liste().get(0).distanceMetres()).isGreaterThan(8000);
    }

    @Test
    void uneVilleTropLoinNeDonneAucunCandidat() {
        dansLeRayon();
        when(villeRepository.trouverLaPlusProche(48.85, 2.35)).thenReturn(Optional.of(marrakech));

        assertThat(service.rechercherMonumentsProches(48.85, 2.35, null).estVide()).isTrue();
        verifyNoInteractions(monumentRepository);
    }

    @Test
    void sansGpsTousLesMonumentsDeLaVilleChoisieSontCandidats() {
        when(villeRepository.existsById(1L)).thenReturn(true);
        when(monumentRepository.findAvecVilleByVilleIdOrderByNomAsc(eq(1L), any()))
                .thenReturn(List.of(koutoubia, tombeaux));

        assertThat(service.rechercherMonumentsProches(null, null, 1L).liste())
                .allSatisfy(p -> assertThat(p.distanceMetres()).isNull())
                .hasSize(2);
        verifyNoInteractions(lieuRepository);
    }

    @Test
    void ilFautUnePositionOuUneVilleExistante() {
        assertThatThrownBy(() -> service.rechercherMonumentsProches(null, null, null))
                .isInstanceOf(RequeteInvalideException.class);
        assertThatThrownBy(() -> service.rechercherMonumentsProches(null, null, 99L))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void laFicheReprendLaFicheCulturelleEtLAcces() {
        koutoubia.setHistoire("Plus grande mosquée de Marrakech.");
        koutoubia.setEpoque("XIIe siècle");
        koutoubia.setStyleArchitectural("Almohade");
        when(monumentRepository.findAvecVilleById(10L)).thenReturn(Optional.of(koutoubia));

        FicheMonumentDto fiche = service.getFicheMonument(10L);

        assertThat(fiche.histoire()).isEqualTo("Plus grande mosquée de Marrakech.");
        assertThat(fiche.epoque()).isEqualTo("XIIe siècle");
        assertThat(fiche.styleArchitectural()).isEqualTo("Almohade");
        assertThat(fiche.ville()).isEqualTo("Marrakech");
        assertThat(fiche.statutOuverture()).isEqualTo(StatutOuverture.ACCES_RESERVE);
        verify(monumentRepository).findAvecVilleById(10L);
    }

    @Test
    void unMonumentInconnuEstIntrouvable() {
        when(monumentRepository.findAvecVilleById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getFicheMonument(99L)).isInstanceOf(RessourceIntrouvableException.class);
    }
}
