package ma.pfa.tourisme.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import ma.pfa.tourisme.admin.dto.EvenementAdminDto;
import ma.pfa.tourisme.admin.dto.EvenementAdminRequest;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.exploration.entity.EvenementCulturel;
import ma.pfa.tourisme.exploration.repository.EvenementCulturelRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EvenementAdminServiceTest {

    private static final LocalDate JOUR = LocalDate.of(2027, 1, 10);

    @Mock
    private EvenementCulturelRepository evenementRepository;
    @Mock
    private VilleRepository villeRepository;
    private EvenementAdminService service;

    @BeforeEach
    void initialiser() {
        service = new EvenementAdminService(evenementRepository, villeRepository);
    }

    @Test
    void creeUnEvenementSansVille() {
        when(evenementRepository.saveAndFlush(any(EvenementCulturel.class))).thenAnswer(i -> i.getArgument(0));

        EvenementAdminDto e = service.creer(new EvenementAdminRequest("Festival", null, JOUR, JOUR, null));

        assertThat(e.villeId()).isNull();
        assertThat(e.dateFin()).isEqualTo(JOUR);
    }

    @Test
    void refuseUneFinAvantLeDebut() {
        assertThatThrownBy(() -> service.creer(new EvenementAdminRequest("Festival", null, JOUR, JOUR.minusDays(1),
                null))).isInstanceOf(RequeteInvalideException.class);
    }
}
