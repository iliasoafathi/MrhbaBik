package ma.pfa.tourisme.tableaubord.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.entity.EvenementCulturel;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.EvenementCulturelRepository;
import ma.pfa.tourisme.tableaubord.dto.EvenementDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class EvenementServiceTest {

    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 12, 12);

    @Mock
    private EvenementCulturelRepository evenementCulturelRepository;
    private EvenementService evenementService;

    @BeforeEach
    void initialiser() {
        Clock horloge = Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneId.of("Africa/Casablanca"));
        evenementService = new EvenementService(evenementCulturelRepository, horloge);
    }

    @Test
    void listerAVenirFiltreAPartirDAujourdhuiEtBorneLaTaille() {
        when(evenementCulturelRepository.trouverAVenir(eq(AUJOURDHUI), eq(null), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        evenementService.listerAVenir(null, -3, 500);

        verify(evenementCulturelRepository).trouverAVenir(AUJOURDHUI, null, PageRequest.of(0, EvenementService.TAILLE_MAX));
    }

    @Test
    void consulterRenvoieLeDetailAvecLaVille() {
        Ville fes = new Ville();
        fes.setId(2L);
        fes.setNom("Fès");
        EvenementCulturel e = new EvenementCulturel();
        e.setId(7L);
        e.setTitre("Festival de Fès des musiques sacrées du monde");
        e.setDateDebut(AUJOURDHUI.plusDays(45));
        e.setVille(fes);
        when(evenementCulturelRepository.findWithVilleById(7L)).thenReturn(Optional.of(e));

        EvenementDto detail = evenementService.consulter(7L);

        assertThat(detail.ville().nom()).isEqualTo("Fès");
        assertThat(detail.dateDebut()).isEqualTo(AUJOURDHUI.plusDays(45));
    }

    @Test
    void consulterUnEvenementInconnuLeveUne404() {
        when(evenementCulturelRepository.findWithVilleById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> evenementService.consulter(99L)).isInstanceOf(RessourceIntrouvableException.class);
    }
}
