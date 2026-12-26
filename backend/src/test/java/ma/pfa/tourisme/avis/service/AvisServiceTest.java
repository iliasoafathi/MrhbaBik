package ma.pfa.tourisme.avis.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.avis.dto.AvisPublieDto;
import ma.pfa.tourisme.avis.dto.ResumeAvisDto;
import ma.pfa.tourisme.avis.entity.Avis;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.commun.ia.ResultatSentiment;
import ma.pfa.tourisme.commun.ia.ServiceIa;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AvisServiceTest {

    private static final String EMAIL = "claire@exemple.ma";
    private static final String TEXTE = "Un jardin magnifique";

    @Mock
    private AvisRepository avisRepository;
    @Mock
    private LieuRepository lieuRepository;
    @Mock
    private VoyageurRepository voyageurRepository;
    @Mock
    private ServiceIa serviceIa;
    private AvisService service;
    private Voyageur claire;
    private Lieu lieu;

    @BeforeEach
    void initialiser() {
        Clock horloge = Clock.fixed(Instant.parse("2026-12-26T11:00:00Z"), ZoneId.of("UTC"));
        service = new AvisService(avisRepository, lieuRepository, voyageurRepository, serviceIa, horloge);
        claire = voyageur(5L, "Claire", "martin");
        lieu = new Lieu();
        lieu.setId(7L);
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(claire));
        when(lieuRepository.findById(7L)).thenReturn(Optional.of(lieu));
        when(lieuRepository.existsById(7L)).thenReturn(true);
        when(avisRepository.resumer(7L)).thenReturn(new ResumeAvisDto(4.5, 2));
        when(avisRepository.modifier(any(), any(Integer.class), any(), any(), any())).thenReturn(1);
    }

    private static Voyageur voyageur(long id, String prenom, String nom) {
        Voyageur v = new Voyageur();
        v.setId(id);
        v.setPrenom(prenom);
        v.setNom(nom);
        return v;
    }

    private Avis avisExistant(Voyageur auteur, Sentiment sentiment) {
        Avis a = new Avis();
        a.setId(9L);
        a.setVoyageur(auteur);
        a.setLieu(lieu);
        a.setTexte(TEXTE);
        a.setNote(4);
        a.setDate(LocalDateTime.of(2026, 12, 1, 10, 0));
        a.setSentiment(sentiment);
        a.setScoreSentiment(sentiment == null ? null : 0.9);
        when(avisRepository.findAvecVoyageurEtLieuById(9L)).thenReturn(Optional.of(a));
        return a;
    }

    @Test
    void publieAvecSentimentScoreEtMoyenneRecalculee() {
        when(serviceIa.analyserSentiment(TEXTE))
                .thenReturn(Optional.of(new ResultatSentiment(Sentiment.POSITIF, 0.93)));

        AvisPublieDto publie = service.publierAvis(EMAIL, 7L, TEXTE, 5);

        ArgumentCaptor<Avis> enregistre = ArgumentCaptor.forClass(Avis.class);
        verify(avisRepository).save(enregistre.capture());
        assertThat(enregistre.getValue().getScoreSentiment()).isEqualTo(0.93);
        assertThat(enregistre.getValue().getDate()).isEqualTo(LocalDateTime.of(2026, 12, 26, 11, 0));
        assertThat(publie.avis().sentiment()).isEqualTo(Sentiment.POSITIF);
        assertThat(publie.avis().auteur()).isEqualTo("Claire M.");
        assertThat(publie.resume().noteMoyenne()).isEqualTo(4.5);
    }

    @Test
    void publieSansSentimentSiLIaEstIndisponible() {
        when(serviceIa.analyserSentiment(TEXTE)).thenReturn(Optional.empty());

        AvisPublieDto publie = service.publierAvis(EMAIL, 7L, TEXTE, 5);

        ArgumentCaptor<Avis> enregistre = ArgumentCaptor.forClass(Avis.class);
        verify(avisRepository).save(enregistre.capture());
        assertThat(enregistre.getValue().getSentiment()).isNull();
        assertThat(enregistre.getValue().getScoreSentiment()).isNull();
        assertThat(publie.avis().sentiment()).isNull();
    }

    @Test
    void refuseUnDeuxiemeAvisSansAppelerLIa() {
        when(avisRepository.existsByVoyageurIdAndLieuId(5L, 7L)).thenReturn(true);

        assertThatThrownBy(() -> service.publierAvis(EMAIL, 7L, TEXTE, 5))
                .isInstanceOf(AvisDejaPublieException.class);
        verifyNoInteractions(serviceIa);
        verify(avisRepository, never()).save(any());
    }

    @Test
    void unDoubleEnvoiSimultaneDonneLaMemeErreur() {
        when(avisRepository.existsByVoyageurIdAndLieuId(5L, 7L)).thenReturn(false, true);
        when(serviceIa.analyserSentiment(TEXTE)).thenReturn(Optional.empty());
        when(avisRepository.save(any())).thenThrow(new DataIntegrityViolationException("uk_avis_voyageur_lieu"));

        assertThatThrownBy(() -> service.publierAvis(EMAIL, 7L, TEXTE, 5))
                .isInstanceOf(AvisDejaPublieException.class);
    }

    @Test
    void refuseUnLieuInconnu() {
        assertThatThrownBy(() -> service.publierAvis(EMAIL, 99L, TEXTE, 5))
                .isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.consulter(99L, null, 0, 10))
                .isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void filtreParSentimentEtBorneLaTailleDePage() {
        when(avisRepository.findByLieuIdAndSentiment(eq(7L), eq(Sentiment.NEGATIF), any()))
                .thenReturn(new PageImpl<>(List.of()));

        service.consulter(7L, Sentiment.NEGATIF, -1, 1000);

        ArgumentCaptor<Pageable> page = ArgumentCaptor.forClass(Pageable.class);
        verify(avisRepository).findByLieuIdAndSentiment(eq(7L), eq(Sentiment.NEGATIF), page.capture());
        assertThat(page.getValue().getPageNumber()).isZero();
        assertThat(page.getValue().getPageSize()).isEqualTo(AvisService.TAILLE_MAX);
    }

    @Test
    void modifierLaNoteSeuleGardeLeSentiment() {
        avisExistant(claire, Sentiment.POSITIF);

        service.modifier(EMAIL, 9L, TEXTE, 2);

        verifyNoInteractions(serviceIa);
        verify(avisRepository).modifier(9L, 2, TEXTE, Sentiment.POSITIF, 0.9);
    }

    @Test
    void modifierLeTexteRelanceLAnalyseEtEffaceLAncienSentimentEnCasDePanne() {
        avisExistant(claire, Sentiment.POSITIF);
        when(serviceIa.analyserSentiment("Finalement très déçu")).thenReturn(Optional.empty());

        service.modifier(EMAIL, 9L, "Finalement très déçu", 1);

        verify(avisRepository).modifier(9L, 1, "Finalement très déçu", null, null);
    }

    @Test
    void refuseDeModifierOuSupprimerLAvisDAutrui() {
        avisExistant(voyageur(6L, "Omar", "Alami"), Sentiment.NEUTRE);

        assertThatThrownBy(() -> service.modifier(EMAIL, 9L, TEXTE, 1)).isInstanceOf(AvisAutruiException.class);
        assertThatThrownBy(() -> service.supprimer(EMAIL, 9L)).isInstanceOf(AvisAutruiException.class);
        verify(avisRepository, never()).deleteById(any());
    }

    @Test
    void supprimeSonPropreAvis() {
        avisExistant(claire, null);
        service.supprimer(EMAIL, 9L);
        verify(avisRepository).deleteById(9L);
    }
}
