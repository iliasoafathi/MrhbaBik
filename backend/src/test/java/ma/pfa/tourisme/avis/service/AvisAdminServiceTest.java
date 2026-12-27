package ma.pfa.tourisme.avis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.pfa.tourisme.avis.dto.AvisAdminDto;
import ma.pfa.tourisme.avis.dto.CompteSentiment;
import ma.pfa.tourisme.avis.dto.StatistiquesAvisDto;
import ma.pfa.tourisme.avis.entity.Avis;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class AvisAdminServiceTest {

    @Mock
    private AvisRepository avisRepository;
    @Mock
    private LieuRepository lieuRepository;
    private AvisAdminService service;

    @BeforeEach
    void initialiser() {
        service = new AvisAdminService(avisRepository, lieuRepository);
    }

    @Test
    void listeTousLesAvisAvecLeurLieu() {
        Voyageur v = new Voyageur();
        v.setPrenom("Claire");
        v.setNom("Martin");
        Ville ville = new Ville();
        ville.setNom("Marrakech");
        Monument m = new Monument();
        m.setId(4L);
        m.setNom("Koutoubia");
        m.setVille(ville);
        Avis a = new Avis();
        a.setVoyageur(v);
        a.setLieu(m);
        a.setSentiment(Sentiment.POSITIF);
        PageRequest attendue = PageRequest.of(0, AvisService.TAILLE_MAX, Sort.by(Sort.Direction.DESC, "date", "id"));
        when(avisRepository.findAvecLieuBy(attendue)).thenReturn(new PageImpl<>(List.of(a)));
        when(avisRepository.findAvecLieuBySentiment(Sentiment.POSITIF, attendue)).thenReturn(new PageImpl<>(List.of(a)));

        AvisAdminDto dto = service.consulterAvis(null, -1, 500).getContent().get(0);

        assertThat(dto.auteur()).isEqualTo("Claire M.");
        assertThat(dto.lieu()).isEqualTo("Koutoubia");
        assertThat(dto.monument()).isTrue();
        assertThat(dto.ville()).isEqualTo("Marrakech");
        assertThat(service.consulterAvis(Sentiment.POSITIF, 0, 50).getContent()).hasSize(1);
    }

    @Test
    void compteLesSentimentsSurUnePeriodeInclusive() {
        when(lieuRepository.existsById(4L)).thenReturn(true);
        when(avisRepository.compterParSentiment(4L, LocalDateTime.of(2026, 12, 1, 0, 0),
                LocalDateTime.of(2027, 1, 1, 0, 0)))
                .thenReturn(List.of(new CompteSentiment(Sentiment.POSITIF, 5L),
                        new CompteSentiment(Sentiment.NEGATIF, 2L), new CompteSentiment(null, 1L)));

        StatistiquesAvisDto s = service.consulterStatistiquesAvis(4L, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 31));

        assertThat(s.sentiments()).containsEntry(Sentiment.POSITIF, 5).containsEntry(Sentiment.NEUTRE, 0)
                .containsEntry(Sentiment.NEGATIF, 2);
        assertThat(s.nonAnalyses()).isEqualTo(1);
        assertThat(s.total()).isEqualTo(8);
    }

    @Test
    void sansFiltreCompteTousLesAvis() {
        when(avisRepository.compterParSentiment(eq(null), any(), any())).thenReturn(List.of());

        StatistiquesAvisDto s = service.consulterStatistiquesAvis(null, null, null);

        assertThat(s.total()).isZero();
        assertThat(s.sentiments()).hasSize(3);
    }

    @Test
    void refuseUnePeriodeInverseeOuUnLieuInconnu() {
        assertThatThrownBy(() -> service.consulterStatistiquesAvis(null, LocalDate.of(2026, 12, 2),
                LocalDate.of(2026, 12, 1))).isInstanceOf(RequeteInvalideException.class);
        assertThatThrownBy(() -> service.consulterStatistiquesAvis(99L, null, null))
                .isInstanceOf(RessourceIntrouvableException.class);
        verifyNoInteractions(avisRepository);
    }
}
