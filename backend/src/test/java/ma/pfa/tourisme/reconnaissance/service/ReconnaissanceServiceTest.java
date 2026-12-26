package ma.pfa.tourisme.reconnaissance.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.ia.CandidatMonument;
import ma.pfa.tourisme.commun.ia.ResultatReconnaissance;
import ma.pfa.tourisme.commun.ia.ServiceIa;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import ma.pfa.tourisme.exploration.dto.FicheMonumentDto;
import ma.pfa.tourisme.exploration.dto.MonumentProcheDto;
import ma.pfa.tourisme.exploration.dto.StatutOuverture;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.service.MonumentService;
import ma.pfa.tourisme.exploration.service.MonumentsProches;
import ma.pfa.tourisme.exploration.service.MonumentsProches.MonumentProche;
import ma.pfa.tourisme.reconnaissance.dto.ReconnaissanceDto;
import ma.pfa.tourisme.reconnaissance.dto.StatutReconnaissance;
import ma.pfa.tourisme.reconnaissance.entity.ReconnaissanceMonument;
import ma.pfa.tourisme.reconnaissance.repository.ReconnaissanceMonumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@ExtendWith(MockitoExtension.class)
class ReconnaissanceServiceTest {

    private static final byte[] PHOTO = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};
    private static final String EMAIL = "claire@exemple.ma";
    private static final List<MonumentProcheDto> SUGGESTIONS =
            List.of(new MonumentProcheDto(10L, "Tour Hassan", "Rabat", 120, StatutOuverture.OUVERT));

    @Mock
    private MonumentService monumentService;
    @Mock
    private ServiceIa serviceIa;
    @Mock
    private ReconnaissanceMonumentRepository reconnaissanceRepository;
    @Mock
    private VoyageurRepository voyageurRepository;
    private ReconnaissanceService service;

    private final Monument tourHassan = new Monument();

    @BeforeEach
    void initialiser() {
        Clock horloge = Clock.fixed(Instant.parse("2026-12-13T11:00:00Z"), ZoneId.of("Africa/Casablanca"));
        service = new ReconnaissanceService(monumentService, serviceIa, reconnaissanceRepository, voyageurRepository,
                horloge);
        Ville rabat = new Ville();
        rabat.setNom("Rabat");
        tourHassan.setId(10L);
        tourHassan.setNom("Tour Hassan");
        tourHassan.setNomAnglais("Hassan Tower");
        tourHassan.setCodeApiVision("TOUR_HASSAN");
        tourHassan.setVille(rabat);
        MonumentsProches proches = new MonumentsProches(List.of(new MonumentProche(tourHassan, 120)));
        lenient().when(monumentService.rechercherMonumentsProches(34.02, -6.82, null)).thenReturn(proches);
        lenient().when(monumentService.versDtos(proches)).thenReturn(SUGGESTIONS);
    }

    private void iaRepond(String code, double score) {
        when(serviceIa.reconnaitre(PHOTO, List.of(new CandidatMonument("TOUR_HASSAN", "Hassan Tower", "Rabat", 120))))
                .thenReturn(Optional.of(new ResultatReconnaissance(code, score)));
    }

    private ReconnaissanceDto scanner(String email) {
        return service.reconnaitre(PHOTO, 34.02, -6.82, null, email);
    }

    @Test
    void unMonumentReconnuDonneSaFicheEtEstEnregistrePourLeVoyageur() {
        FicheMonumentDto fiche = mock(FicheMonumentDto.class);
        Voyageur claire = new Voyageur();
        iaRepond("TOUR_HASSAN", 0.94);
        when(monumentService.versFiche(tourHassan)).thenReturn(fiche);
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(claire));

        assertThat(scanner(EMAIL)).isEqualTo(
                new ReconnaissanceDto(StatutReconnaissance.RECONNU, 0.94, fiche, List.of()));

        ArgumentCaptor<ReconnaissanceMonument> capture = ArgumentCaptor.forClass(ReconnaissanceMonument.class);
        verify(reconnaissanceRepository).save(capture.capture());
        ReconnaissanceMonument r = capture.getValue();
        assertThat(r.getMonument()).isSameAs(tourHassan);
        assertThat(r.getVoyageur()).isSameAs(claire);
        assertThat(r.getScoreConfiance()).isEqualTo(0.94);
        assertThat(r.getLatitude()).isEqualTo(34.02);
        assertThat(r.getDate()).isEqualTo(LocalDateTime.of(2026, 12, 13, 12, 0));
        assertThat(r.getPhotoUrl()).as("les photos ne sont pas conservées").isNull();
    }

    @Test
    void unMonumentNonReconnuDonneDesSuggestionsEtEstEnregistreSansMonument() {
        iaRepond(null, 0.31);
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(new Voyageur()));

        assertThat(scanner(EMAIL)).isEqualTo(
                new ReconnaissanceDto(StatutReconnaissance.NON_RECONNU, 0.31, null, SUGGESTIONS));

        ArgumentCaptor<ReconnaissanceMonument> capture = ArgumentCaptor.forClass(ReconnaissanceMonument.class);
        verify(reconnaissanceRepository).save(capture.capture());
        assertThat(capture.getValue().getMonument()).isNull();
    }

    @Test
    void unEchecDeLHistoriqueNeFaitPasPerdreLeResultat() {
        iaRepond("TOUR_HASSAN", 0.94);
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(new Voyageur()));
        when(reconnaissanceRepository.save(any())).thenThrow(new DataIntegrityViolationException("contrainte"));

        assertThat(scanner(EMAIL).statut()).isEqualTo(StatutReconnaissance.RECONNU);
    }

    @Test
    void unVisiteurScanneSansHistorique() {
        iaRepond("TOUR_HASSAN", 0.94);

        assertThat(scanner(null).statut()).isEqualTo(StatutReconnaissance.RECONNU);
        verifyNoInteractions(reconnaissanceRepository, voyageurRepository);
    }

    @Test
    void unAdministrateurNAPasDHistorique() {
        iaRepond("TOUR_HASSAN", 0.94);
        when(voyageurRepository.findByEmail("admin@exemple.ma")).thenReturn(Optional.empty());

        assertThat(scanner("admin@exemple.ma").statut()).isEqualTo(StatutReconnaissance.RECONNU);
        verifyNoInteractions(reconnaissanceRepository);
    }

    @Test
    void siLIaEstIndisponibleLesSuggestionsRestentProposeesSansEnregistrement() {
        when(serviceIa.reconnaitre(any(), anyList())).thenReturn(Optional.empty());

        assertThat(scanner(EMAIL)).isEqualTo(
                new ReconnaissanceDto(StatutReconnaissance.SERVICE_INDISPONIBLE, null, null, SUGGESTIONS));
        verifyNoInteractions(reconnaissanceRepository);
    }

    @Test
    void sansMonumentProcheLIaNEstPasAppelee() {
        when(monumentService.rechercherMonumentsProches(48.85, 2.35, null))
                .thenReturn(new MonumentsProches(List.of()));

        assertThat(service.reconnaitre(PHOTO, 48.85, 2.35, null, EMAIL).statut())
                .isEqualTo(StatutReconnaissance.AUCUN_MONUMENT_PROCHE);
        verifyNoInteractions(serviceIa, reconnaissanceRepository);
    }

    static Stream<byte[]> formatsAcceptes() {
        return Stream.of(PHOTO, new byte[] {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0},
                "RIFF1234WEBPVP8 ".getBytes(StandardCharsets.US_ASCII));
    }

    @ParameterizedTest
    @MethodSource("formatsAcceptes")
    void jpegPngEtWebpSontAcceptes(byte[] photo) {
        assertThatCode(() -> FormatPhoto.verifier(photo)).doesNotThrowAnyException();
    }

    static Stream<byte[]> photosRefusees() {
        return Stream.of(new byte[0], "GIF89a....".getBytes(StandardCharsets.US_ASCII),
                "RIFF1234WAVE".getBytes(StandardCharsets.US_ASCII), "<svg/>".getBytes(StandardCharsets.US_ASCII),
                new byte[] {(byte) 0xFF}, Arrays.copyOf(PHOTO, FormatPhoto.TAILLE_MAX + 1));
    }

    @ParameterizedTest
    @MethodSource("photosRefusees")
    void lesAutresFichiersSontRefusesAvantTouteRecherche(byte[] photo) {
        assertThatThrownBy(() -> service.reconnaitre(photo, 34.02, -6.82, null, null))
                .isInstanceOf(RequeteInvalideException.class);
        verifyNoInteractions(monumentService, serviceIa);
    }
}
