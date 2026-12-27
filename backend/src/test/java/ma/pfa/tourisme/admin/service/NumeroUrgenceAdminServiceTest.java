package ma.pfa.tourisme.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import ma.pfa.tourisme.admin.dto.NumeroUrgenceAdminDto;
import ma.pfa.tourisme.admin.dto.NumeroUrgenceAdminRequest;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.entity.NumeroUrgence;
import ma.pfa.tourisme.exploration.repository.NumeroUrgenceRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NumeroUrgenceAdminServiceTest {

    @Mock
    private NumeroUrgenceRepository numeroRepository;
    @Mock
    private VilleRepository villeRepository;
    private NumeroUrgenceAdminService service;

    @BeforeEach
    void initialiser() {
        service = new NumeroUrgenceAdminService(numeroRepository, villeRepository);
    }

    @Test
    void creeUnNumeroNational() {
        when(numeroRepository.saveAndFlush(any(NumeroUrgence.class))).thenAnswer(i -> i.getArgument(0));

        NumeroUrgenceAdminDto n = service.creer(new NumeroUrgenceAdminRequest("Police", " 19 ", null));

        assertThat(n.numero()).isEqualTo("19");
        assertThat(n.ville()).isNull();
    }

    @Test
    void signaleUnNumeroIntrouvable() {
        assertThatThrownBy(() -> service.modifier(5L, new NumeroUrgenceAdminRequest("Police", "19", null)))
                .isInstanceOf(RessourceIntrouvableException.class);
    }
}
