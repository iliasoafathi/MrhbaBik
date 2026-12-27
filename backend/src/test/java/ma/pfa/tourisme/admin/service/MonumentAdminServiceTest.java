package ma.pfa.tourisme.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import ma.pfa.tourisme.admin.dto.MonumentAdminDto;
import ma.pfa.tourisme.admin.dto.MonumentAdminRequest;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.MonumentRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MonumentAdminServiceTest {

    private static final MonumentAdminRequest KOUTOUBIA = new MonumentAdminRequest("Koutoubia", null, 31.62, -7.99,
            null, 1L, "Mosquée almohade", "XIIe siècle", "Almohade", "koutoubia", "");

    @Mock
    private MonumentRepository monumentRepository;
    @Mock
    private VilleRepository villeRepository;
    @Mock
    private AvisRepository avisRepository;
    private MonumentAdminService service;
    private Ville ville;

    @BeforeEach
    void initialiser() {
        service = new MonumentAdminService(monumentRepository, villeRepository, avisRepository);
        ville = new Ville();
        ville.setId(1L);
        ville.setNom("Marrakech");
    }

    private Monument monument(long id) {
        Monument m = new Monument();
        m.setId(id);
        m.setVille(ville);
        m.setCodeApiVision("KOUTOUBIA");
        return m;
    }

    @Test
    void creeUnMonumentAvecUnCodeEnMajuscules() {
        when(villeRepository.findById(1L)).thenReturn(Optional.of(ville));
        when(monumentRepository.saveAndFlush(any(Monument.class))).thenAnswer(i -> i.getArgument(0));

        MonumentAdminDto m = service.creer(KOUTOUBIA);

        assertThat(m.codeApiVision()).isEqualTo("KOUTOUBIA");
        assertThat(m.nomAnglais()).isNull();
    }

    @Test
    void unMonumentPeutGarderSonCode() {
        Monument m = monument(2L);
        when(monumentRepository.findById(2L)).thenReturn(Optional.of(m));
        when(monumentRepository.findByCodeApiVision("KOUTOUBIA")).thenReturn(Optional.of(m));
        when(villeRepository.findById(1L)).thenReturn(Optional.of(ville));
        when(monumentRepository.saveAndFlush(m)).thenReturn(m);

        assertThat(service.modifier(2L, KOUTOUBIA).nom()).isEqualTo("Koutoubia");
    }

    @Test
    void refuseUnCodeDejaUtilise() {
        when(monumentRepository.findByCodeApiVision("KOUTOUBIA")).thenReturn(Optional.of(monument(2L)));

        assertThatThrownBy(() -> service.creer(KOUTOUBIA)).isInstanceOf(ConflitContenuException.class);
        verify(monumentRepository, never()).saveAndFlush(any());
    }

    @Test
    void gardeUnMonumentQuiADesAvis() {
        when(monumentRepository.findById(2L)).thenReturn(Optional.of(monument(2L)));
        when(avisRepository.existsByLieuId(2L)).thenReturn(true);

        assertThatThrownBy(() -> service.supprimer(2L)).isInstanceOf(ConflitContenuException.class);
        verify(monumentRepository, never()).delete(any(Monument.class));
    }
}
