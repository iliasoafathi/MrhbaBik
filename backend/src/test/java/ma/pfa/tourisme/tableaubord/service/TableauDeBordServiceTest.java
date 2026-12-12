package ma.pfa.tourisme.tableaubord.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.externe.MeteoActuelle;
import ma.pfa.tourisme.commun.externe.OpenMeteoClient;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import ma.pfa.tourisme.tableaubord.dto.MeteoDto;
import ma.pfa.tourisme.tableaubord.dto.TableauDeBordDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TableauDeBordServiceTest {

    @Mock
    private VilleRepository villeRepository;
    @Mock
    private OpenMeteoClient openMeteoClient;
    @Mock
    private SuggestionService suggestionService;
    @InjectMocks
    private TableauDeBordService tableauDeBordService;

    private static Ville marrakech() {
        Ville v = new Ville();
        v.setId(1L);
        v.setNom("Marrakech");
        v.setRegion("Marrakech-Safi");
        v.setLatitude(31.6295);
        v.setLongitude(-7.9811);
        return v;
    }

    @Test
    void sansPositionUtiliseLaVilleParDefaut() {
        when(villeRepository.findByNomIgnoreCase("Marrakech")).thenReturn(Optional.of(marrakech()));
        when(openMeteoClient.meteoActuelle(31.63, -7.98)).thenReturn(Optional.of(new MeteoActuelle(22, 0, 8, true)));
        when(suggestionService.suggerer(any(), eq(1L))).thenReturn(List.of());

        TableauDeBordDto tableau = tableauDeBordService.consulter(null, null);

        assertThat(tableau.positionParDefaut()).isTrue();
        assertThat(tableau.distanceKm()).isNull();
        assertThat(tableau.ville().nom()).isEqualTo("Marrakech");
        assertThat(tableau.meteo().disponible()).isTrue();
        assertThat(tableau.meteo().libelle()).isEqualTo("Ciel dégagé");
        assertThat(tableau.meteo().source()).isEqualTo(MeteoDto.SOURCE);
    }

    @Test
    void avecPositionCherchelaVilleLaPlusProcheEtArrondit() {
        when(villeRepository.trouverLaPlusProche(31.6401, -8.0012)).thenReturn(Optional.of(marrakech()));
        when(openMeteoClient.meteoActuelle(anyDouble(), anyDouble())).thenReturn(Optional.empty());
        when(suggestionService.suggerer(any(), eq(1L))).thenReturn(List.of());

        TableauDeBordDto tableau = tableauDeBordService.consulter(31.6401, -8.0012);

        verify(openMeteoClient).meteoActuelle(31.64, -8.0);
        assertThat(tableau.positionParDefaut()).isFalse();
        assertThat(tableau.distanceKm()).isBetween(1.0, 3.0);
    }

    @Test
    void meteoIndisponibleNeCassePasLeTableau() {
        when(villeRepository.findByNomIgnoreCase("Marrakech")).thenReturn(Optional.of(marrakech()));
        when(openMeteoClient.meteoActuelle(anyDouble(), anyDouble())).thenReturn(Optional.empty());
        when(suggestionService.suggerer(any(), eq(1L))).thenReturn(List.of());

        TableauDeBordDto tableau = tableauDeBordService.consulter(null, null);

        assertThat(tableau.meteo().disponible()).isFalse();
        assertThat(tableau.meteo().source()).isEqualTo(MeteoDto.SOURCE);
        assertThat(tableau.raisonSuggestions()).isNotBlank();
    }

    @Test
    void positionIncompleteOuHorsLimitesEstRefusee() {
        assertThatThrownBy(() -> tableauDeBordService.consulter(31.6, null))
                .isInstanceOf(RequeteInvalideException.class);
        assertThatThrownBy(() -> tableauDeBordService.consulter(95.0, 10.0))
                .isInstanceOf(RequeteInvalideException.class);
        verifyNoInteractions(openMeteoClient);
    }
}
