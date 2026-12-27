package ma.pfa.tourisme.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.admin.dto.LieuAdminDto;
import ma.pfa.tourisme.admin.dto.LieuAdminRequest;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

@ExtendWith(MockitoExtension.class)
class LieuAdminServiceTest {

    @Mock
    private LieuRepository lieuRepository;
    @Mock
    private VilleRepository villeRepository;
    @Mock
    private AvisRepository avisRepository;
    private LieuAdminService service;
    private Ville marrakech;

    private static final LieuAdminRequest CAFE = new LieuAdminRequest(" Café des Épices ", CategorieLieu.CAFE, " ",
            31.63, -7.98, "Mo-Su 09:00-22:00", 1L);

    @BeforeEach
    void initialiser() {
        service = new LieuAdminService(lieuRepository, villeRepository, avisRepository);
        marrakech = new Ville();
        marrakech.setId(1L);
        marrakech.setNom("Marrakech");
    }

    private Lieu lieu() {
        Lieu l = new Lieu();
        l.setId(8L);
        l.setNom("Ancien nom");
        l.setVille(marrakech);
        return l;
    }

    @Test
    void creeEtModifieUnLieu() {
        when(villeRepository.findById(1L)).thenReturn(Optional.of(marrakech));
        when(lieuRepository.saveAndFlush(any(Lieu.class))).thenAnswer(i -> i.getArgument(0));
        Lieu existant = lieu();
        when(lieuRepository.findById(8L)).thenReturn(Optional.of(existant));

        LieuAdminDto cree = service.creer(CAFE);
        service.modifier(8L, CAFE);

        assertThat(cree.nom()).isEqualTo("Café des Épices");
        assertThat(cree.adresse()).isNull();
        assertThat(cree.ville()).isEqualTo("Marrakech");
        assertThat(existant.getNom()).isEqualTo("Café des Épices");
        assertThat(existant.getCategorie()).isEqualTo(CategorieLieu.CAFE);
    }

    @Test
    @SuppressWarnings("unchecked")
    void borneLaPagination() {
        when(lieuRepository.findAll(any(Specification.class),
                eq(PageRequest.of(0, GestionContenu.TAILLE_MAX, Sort.by("nom", "id")))))
                .thenReturn(new PageImpl<>(List.of(lieu())));

        assertThat(service.lister("café", 1L, -2, 1000).getContent()).hasSize(1);
    }

    @Test
    void refuseUneVilleInconnue() {
        assertThatThrownBy(() -> service.creer(CAFE)).isInstanceOf(RequeteInvalideException.class);
        verify(lieuRepository, never()).saveAndFlush(any());
    }

    @Test
    void neGerePasLesMonuments() {
        when(lieuRepository.findById(3L)).thenReturn(Optional.of(new Monument()));

        assertThatThrownBy(() -> service.supprimer(3L)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void supprimeUnLieuSansAvis() {
        Lieu l = lieu();
        when(lieuRepository.findById(8L)).thenReturn(Optional.of(l));

        service.supprimer(8L);

        verify(lieuRepository).delete(l);
    }

    @Test
    void gardeUnLieuQuiADesAvis() {
        when(lieuRepository.findById(8L)).thenReturn(Optional.of(lieu()));
        when(avisRepository.existsByLieuId(8L)).thenReturn(true);

        assertThatThrownBy(() -> service.supprimer(8L)).isInstanceOf(ConflitContenuException.class);
        verify(lieuRepository, never()).delete(any(Lieu.class));
    }
}
