package ma.pfa.tourisme.tableaubord.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import ma.pfa.tourisme.exploration.entity.NumeroUrgence;
import ma.pfa.tourisme.exploration.repository.NumeroUrgenceRepository;
import ma.pfa.tourisme.tableaubord.dto.NumeroUrgenceDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NumeroUrgenceServiceTest {

    @Mock
    private NumeroUrgenceRepository numeroUrgenceRepository;
    @InjectMocks
    private NumeroUrgenceService numeroUrgenceService;

    @Test
    void sansVilleRenvoieLesNumerosNationaux() {
        NumeroUrgence police = new NumeroUrgence();
        police.setId(1L);
        police.setService("Police");
        police.setNumero("19");
        when(numeroUrgenceRepository.findByVilleIsNullOrderByIdAsc()).thenReturn(List.of(police));

        List<NumeroUrgenceDto> numeros = numeroUrgenceService.lister(null);

        assertThat(numeros).containsExactly(new NumeroUrgenceDto(1L, "Police", "19", null));
    }

    @Test
    void avecVilleInclutLesNumerosLocaux() {
        when(numeroUrgenceRepository.findByVilleIsNullOrVilleIdOrderByIdAsc(3L)).thenReturn(List.of());

        numeroUrgenceService.lister(3L);

        verify(numeroUrgenceRepository).findByVilleIsNullOrVilleIdOrderByIdAsc(3L);
    }
}
