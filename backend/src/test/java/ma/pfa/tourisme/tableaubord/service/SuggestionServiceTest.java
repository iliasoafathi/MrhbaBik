package ma.pfa.tourisme.tableaubord.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.commun.externe.MeteoActuelle;
import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.MonumentRepository;
import ma.pfa.tourisme.tableaubord.dto.SuggestionDto;
import ma.pfa.tourisme.tableaubord.service.SuggestionService.TypeSuggestion;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Limit;

@ExtendWith(MockitoExtension.class)
class SuggestionServiceTest {

    @Mock
    private LieuRepository lieuRepository;
    @Mock
    private MonumentRepository monumentRepository;
    @InjectMocks
    private SuggestionService suggestionService;

    private static List<TypeSuggestion> types(Optional<MeteoActuelle> meteo) {
        return SuggestionService.choisirRegle(meteo).types();
    }

    @Test
    void beauTempsSuggereJardinsEtRemparts() {
        assertThat(types(Optional.of(new MeteoActuelle(24, 0, 10, true))))
                .containsExactly(TypeSuggestion.JARDINS, TypeSuggestion.MONUMENTS, TypeSuggestion.TERRASSE);
    }

    @Test
    void pluieSuggereDesVisitesALAbri() {
        assertThat(types(Optional.of(new MeteoActuelle(24, 63, 20, true))).get(0)).isEqualTo(TypeSuggestion.MUSEES);
        assertThat(types(Optional.of(new MeteoActuelle(5, 95, 20, true)))).doesNotContain(TypeSuggestion.JARDINS);
    }

    @Test
    void forteChaleurMetLesJardinsEnDernier() {
        assertThat(types(Optional.of(new MeteoActuelle(SuggestionService.SEUIL_CHALEUR, 0, 5, true))))
                .containsExactly(TypeSuggestion.MUSEES, TypeSuggestion.TERRASSE, TypeSuggestion.JARDINS);
    }

    @Test
    void nuitSuggereUnDiner() {
        assertThat(types(Optional.of(new MeteoActuelle(18, 0, 5, false))).get(0)).isEqualTo(TypeSuggestion.DINER);
    }

    @Test
    void meteoIndisponibleDonneDesSuggestionsGeneriques() {
        SuggestionService.Regle regle = SuggestionService.choisirRegle(Optional.empty());
        assertThat(regle.types()).isNotEmpty();
        assertThat(regle.raison()).contains("quel que soit le temps");
    }

    @Test
    void suggererAjouteLesLieuxDeLaVille() {
        Lieu jardin = new Lieu();
        jardin.setId(5L);
        jardin.setNom("Jardin Majorelle");
        when(lieuRepository.findByVilleIdAndCategorieOrderByNomAsc(eq(1L), eq(CategorieLieu.JARDIN), any(Limit.class)))
                .thenReturn(List.of(jardin));
        when(monumentRepository.findByVilleIdOrderByNomAsc(eq(1L), any(Limit.class))).thenReturn(List.of());
        when(lieuRepository.findByVilleIdAndCategorieOrderByNomAsc(eq(1L), eq(CategorieLieu.CAFE), any(Limit.class)))
                .thenReturn(List.of());

        List<SuggestionDto> suggestions = suggestionService.suggerer(
                SuggestionService.choisirRegle(Optional.of(new MeteoActuelle(24, 1, 10, true))), 1L);

        assertThat(suggestions).extracting(SuggestionDto::code).containsExactly("JARDINS", "MONUMENTS", "TERRASSE");
        assertThat(suggestions.get(0).lieux()).singleElement()
                .satisfies(l -> assertThat(l.nom()).isEqualTo("Jardin Majorelle"));
        assertThat(suggestions.get(1).lieux()).isEmpty();
    }

    @Test
    void codesMeteoInconnusRestentLisibles() {
        assertThat(ConditionMeteo.depuisCode(1234)).isEqualTo(ConditionMeteo.INCONNU);
        assertThat(ConditionMeteo.depuisCode(0).icone(false)).isEqualTo("clear_night");
        assertThat(ConditionMeteo.depuisCode(81).intemperie()).isTrue();
    }
}
