package ma.pfa.tourisme.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.util.Optional;
import ma.pfa.tourisme.admin.dto.ActiviteAdminDto;
import ma.pfa.tourisme.admin.dto.ActiviteAdminRequest;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.exploration.entity.Activite;
import ma.pfa.tourisme.exploration.entity.Partenaire;
import ma.pfa.tourisme.exploration.entity.TypeActivite;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.ActiviteRepository;
import ma.pfa.tourisme.exploration.repository.PartenaireRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ActiviteAdminServiceTest {

    private static final ActiviteAdminRequest SURF = new ActiviteAdminRequest("Cours de surf", TypeActivite.LOISIR,
            null, 350.0, Devise.MAD, "https://www.kkday.com", 1L, 2L);

    @Mock
    private ActiviteRepository activiteRepository;
    @Mock
    private VilleRepository villeRepository;
    @Mock
    private PartenaireRepository partenaireRepository;
    private ActiviteAdminService service;

    @BeforeEach
    void initialiser() {
        service = new ActiviteAdminService(activiteRepository, villeRepository, partenaireRepository);
        Ville ville = new Ville();
        ville.setId(1L);
        ville.setNom("Essaouira");
        when(villeRepository.findById(1L)).thenReturn(Optional.of(ville));
    }

    @Test
    void creeUneActiviteRattacheeAUnPartenaire() {
        Partenaire p = new Partenaire();
        p.setId(2L);
        p.setNom("KKday");
        when(partenaireRepository.findById(2L)).thenReturn(Optional.of(p));
        when(activiteRepository.saveAndFlush(any(Activite.class))).thenAnswer(i -> i.getArgument(0));

        ActiviteAdminDto a = service.creer(SURF);

        assertThat(a.partenaire()).isEqualTo("KKday");
        assertThat(a.prix()).isEqualTo(350.0);
    }

    @Test
    void refuseUnPartenaireInconnu() {
        assertThatThrownBy(() -> service.creer(SURF)).isInstanceOf(RequeteInvalideException.class);
    }
}
