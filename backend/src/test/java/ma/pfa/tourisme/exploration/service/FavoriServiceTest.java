package ma.pfa.tourisme.exploration.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import ma.pfa.tourisme.exploration.dto.FavoriDto;
import ma.pfa.tourisme.exploration.entity.Favori;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.FavoriRepository;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FavoriServiceTest {

    private static final String EMAIL = "claire@exemple.ma";
    private static final LocalDateTime MAINTENANT = LocalDateTime.of(2026, 12, 12, 12, 0);

    @Mock
    private FavoriRepository favoriRepository;
    @Mock
    private LieuRepository lieuRepository;
    @Mock
    private VoyageurRepository voyageurRepository;
    private FavoriService favoriService;
    private Voyageur claire;

    @BeforeEach
    void initialiser() {
        Clock horloge = Clock.fixed(Instant.parse("2026-12-12T11:00:00Z"), ZoneId.of("Africa/Casablanca"));
        favoriService = new FavoriService(favoriRepository, lieuRepository, voyageurRepository, horloge);
        claire = new Voyageur();
        claire.setId(5L);
    }

    private static Lieu koutoubia() {
        Ville ville = new Ville();
        ville.setNom("Marrakech");
        Monument m = new Monument();
        m.setId(1L);
        m.setNom("Mosquée Koutoubia");
        m.setHoraires("Extérieur visible en permanence ; intérieur réservé aux musulmans");
        m.setVille(ville);
        return m;
    }

    @Test
    void ajouteUnFavoriSansDoublonDateDeMaintenant() {
        Favori cree = new Favori();
        cree.setLieu(koutoubia());
        cree.setDateAjout(MAINTENANT);
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(claire));
        when(lieuRepository.existsById(1L)).thenReturn(true);
        when(favoriRepository.findByVoyageurIdAndLieuId(5L, 1L)).thenReturn(Optional.of(cree));

        FavoriDto f = favoriService.ajouter(EMAIL, 1L);

        verify(favoriRepository).ajouterSiAbsent(5L, 1L, MAINTENANT);
        assertThat(f.monument()).isTrue();
        assertThat(f.dateAjout()).isEqualTo(MAINTENANT);
        assertThat(f.ville()).isEqualTo("Marrakech");
    }

    @Test
    void ajouterUnLieuInconnuDonne404() {
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(claire));
        when(lieuRepository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> favoriService.ajouter(EMAIL, 9L)).isInstanceOf(RessourceIntrouvableException.class);
        verify(favoriRepository, never()).ajouterSiAbsent(any(), any(), any());
    }

    @Test
    void retirerSupprimeLeFavoriDuVoyageurSeulement() {
        Favori existant = new Favori();
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(claire));
        when(favoriRepository.findByVoyageurIdAndLieuId(5L, 1L)).thenReturn(Optional.of(existant));

        favoriService.retirer(EMAIL, 1L);

        verify(favoriRepository).delete(existant);
    }

    @Test
    void retirerUnLieuAbsentEstSansEffet() {
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(claire));
        when(favoriRepository.findByVoyageurIdAndLieuId(5L, 1L)).thenReturn(Optional.empty());

        favoriService.retirer(EMAIL, 1L);

        verify(favoriRepository, never()).delete(any());
    }

    @Test
    void listeLesFavorisAvecLeurStatut() {
        Favori f = new Favori();
        f.setLieu(koutoubia());
        f.setDateAjout(MAINTENANT);
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(claire));
        when(favoriRepository.findByVoyageurIdOrderByDateAjoutDesc(5L)).thenReturn(List.of(f));

        assertThat(favoriService.mesFavoris(EMAIL)).singleElement()
                .satisfies(d -> assertThat(d.statutOuverture().name()).isEqualTo("ACCES_RESERVE"));
    }
}
