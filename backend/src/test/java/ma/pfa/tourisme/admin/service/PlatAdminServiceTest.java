package ma.pfa.tourisme.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import ma.pfa.tourisme.admin.dto.PlatAdminRequest;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.exploration.entity.Plat;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.PlatRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PlatAdminServiceTest {

    private static final PlatAdminRequest TANJIA = new PlatAdminRequest("Tanjia", "Viande confite", "", 1L);

    @Mock
    private PlatRepository platRepository;
    @Mock
    private VilleRepository villeRepository;
    private PlatAdminService service;

    @BeforeEach
    void initialiser() {
        service = new PlatAdminService(platRepository, villeRepository);
    }

    @Test
    void creeUnPlat() {
        Ville ville = new Ville();
        ville.setId(1L);
        ville.setNom("Marrakech");
        when(villeRepository.findById(1L)).thenReturn(Optional.of(ville));
        when(platRepository.saveAndFlush(any(Plat.class))).thenAnswer(i -> i.getArgument(0));

        var p = service.creer(TANJIA);

        assertThat(p.ville()).isEqualTo("Marrakech");
        assertThat(p.imageUrl()).isNull();
    }

    @Test
    void refuseUneVilleInconnue() {
        assertThatThrownBy(() -> service.creer(TANJIA)).isInstanceOf(RequeteInvalideException.class);
    }
}
