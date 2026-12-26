package ma.pfa.tourisme.avis.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.stream.LongStream;
import ma.pfa.tourisme.avis.entity.Avis;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.commun.ia.ResultatSentiment;
import ma.pfa.tourisme.commun.ia.ServiceIa;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Limit;

@ExtendWith(MockitoExtension.class)
class ReanalyseAvisTest {

    private static final Limit LOT = Limit.of(2);

    @Mock
    private AvisRepository avisRepository;
    @Mock
    private ServiceIa serviceIa;
    private ReanalyseAvis reanalyse;

    @BeforeEach
    void initialiser() {
        reanalyse = new ReanalyseAvis(avisRepository, serviceIa, 2);
    }

    private void enAttenteApres(long id, long... ids) {
        List<Avis> avis = LongStream.of(ids).mapToObj(i -> {
            Avis a = new Avis();
            a.setId(i);
            a.setTexte("avis " + i);
            return a;
        }).toList();
        when(avisRepository.findBySentimentIsNullAndIdGreaterThanOrderByIdAsc(id, LOT)).thenReturn(avis);
    }

    private void iaRepond(long id) {
        when(serviceIa.analyserSentiment("avis " + id))
                .thenReturn(Optional.of(new ResultatSentiment(Sentiment.NEUTRE, 0.6)));
    }

    @Test
    void completeLesAvisLotParLot() {
        enAttenteApres(0, 1, 2);
        enAttenteApres(2, 3);
        iaRepond(1);
        iaRepond(2);
        iaRepond(3);

        reanalyse.reanalyser();
        verify(avisRepository, never()).enregistrerSentiment(3L, "avis 3", Sentiment.NEUTRE, 0.6);
        reanalyse.reanalyser();

        for (long id = 1; id <= 3; id++) {
            verify(avisRepository).enregistrerSentiment(id, "avis " + id, Sentiment.NEUTRE, 0.6);
        }
    }

    @Test
    void sArreteAuPremierEchecSansErreurSiLIaEstIndisponible() {
        enAttenteApres(0, 1, 2);
        when(serviceIa.analyserSentiment(any())).thenReturn(Optional.empty());

        assertThatCode(reanalyse::reanalyser).doesNotThrowAnyException();

        verify(serviceIa, times(1)).analyserSentiment(any());
        verify(avisRepository, never()).enregistrerSentiment(anyLong(), any(), any(), any());
    }

    @Test
    void unAvisRefuseParLIaNeBloquePasLesSuivantsEtSeraRetente() {
        enAttenteApres(0, 1, 2);
        enAttenteApres(1, 2);
        enAttenteApres(2);
        when(serviceIa.analyserSentiment("avis 1")).thenReturn(Optional.empty());
        iaRepond(2);

        reanalyse.reanalyser(); // échec sur 1
        reanalyse.reanalyser(); // reprend à 2
        verify(avisRepository).enregistrerSentiment(2L, "avis 2", Sentiment.NEUTRE, 0.6);
        reanalyse.reanalyser(); // plus rien après 2 : repart du début

        verify(serviceIa, times(2)).analyserSentiment("avis 1");
    }

    @Test
    void nAppellePasLIaSansAvisEnAttente() {
        enAttenteApres(0);
        reanalyse.reanalyser();
        verifyNoInteractions(serviceIa);
    }
}
