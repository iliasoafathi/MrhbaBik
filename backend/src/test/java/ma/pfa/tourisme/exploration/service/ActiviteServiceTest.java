package ma.pfa.tourisme.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.dto.ActiviteDto;
import ma.pfa.tourisme.exploration.dto.ActiviteResumeDto;
import ma.pfa.tourisme.exploration.entity.Activite;
import ma.pfa.tourisme.exploration.entity.Partenaire;
import ma.pfa.tourisme.exploration.entity.TypeActivite;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.ActiviteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class ActiviteServiceTest {

    @Mock
    private ActiviteRepository activiteRepository;
    @InjectMocks
    private ActiviteService activiteService;

    private static Activite activite() {
        Ville ville = new Ville();
        ville.setId(1L);
        ville.setNom("Marrakech");
        Partenaire partenaire = new Partenaire();
        partenaire.setNom("KKday");
        Activite a = new Activite();
        a.setId(3L);
        a.setTitre("Visite guidée de la médina");
        a.setType(TypeActivite.VISITE_GUIDEE);
        a.setPrix(350);
        a.setDevise(Devise.MAD);
        a.setLienReservation("https://www.kkday.com");
        a.setVille(ville);
        a.setPartenaire(partenaire);
        return a;
    }

    @Test
    @SuppressWarnings("unchecked")
    void rechercheAvecFiltresEtTailleBornee() {
        when(activiteRepository.findAll(any(Specification.class), eq(PageRequest.of(0, ActiviteService.TAILLE_MAX,
                Sort.by("titre", "id"))))).thenReturn(new PageImpl<>(List.of(activite())));

        List<ActiviteResumeDto> resultat = activiteService
                .rechercher(1L, TypeActivite.VISITE_GUIDEE, 500.0, "médina", 0, 500).getContent();

        assertThat(resultat).singleElement().satisfies(a -> {
            assertThat(a.ville()).isEqualTo("Marrakech");
            assertThat(a.partenaire()).isEqualTo("KKday");
            assertThat(a.prix()).isEqualTo(350);
        });
    }

    @Test
    void refuseUnPrixMaximumNegatif() {
        assertThatThrownBy(() -> activiteService.rechercher(null, null, -1.0, null, 0, 20))
                .isInstanceOf(RequeteInvalideException.class);
        verifyNoInteractions(activiteRepository);
    }

    @Test
    void leDetailContientLeLienDuPartenaire() {
        when(activiteRepository.findWithVilleAndPartenaireById(3L)).thenReturn(Optional.of(activite()));

        ActiviteDto a = activiteService.consulter(3L);

        assertThat(a.lienReservation()).isEqualTo("https://www.kkday.com");
        assertThat(a.villeId()).isEqualTo(1L);
        verify(activiteRepository).findWithVilleAndPartenaireById(3L);
    }

    @Test
    void uneActiviteInconnueDonne404() {
        when(activiteRepository.findWithVilleAndPartenaireById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> activiteService.consulter(9L)).isInstanceOf(RessourceIntrouvableException.class);
    }
}
