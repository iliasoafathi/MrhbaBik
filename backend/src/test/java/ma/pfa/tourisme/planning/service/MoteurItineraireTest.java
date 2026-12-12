package ma.pfa.tourisme.planning.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.entity.Plat;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.PlatRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import ma.pfa.tourisme.planning.dto.CriteresVoyageRequest;
import ma.pfa.tourisme.planning.entity.ActiviteProgrammee;
import ma.pfa.tourisme.planning.entity.JourItineraire;
import ma.pfa.tourisme.planning.entity.Standing;
import ma.pfa.tourisme.planning.entity.Thematique;
import ma.pfa.tourisme.planning.entity.TypeCompagnon;
import ma.pfa.tourisme.planning.entity.Voyage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MoteurItineraireTest {

    @Mock
    private VilleRepository villeRepository;
    @Mock
    private LieuRepository lieuRepository;
    @Mock
    private PlatRepository platRepository;
    private MoteurItineraire moteur;

    private final Ville marrakech = ville(1L, "Marrakech");
    private final Ville fes = ville(2L, "Fès");
    private final Ville meknes = ville(3L, "Meknès");
    private long prochainId = 100;

    @BeforeEach
    void initialiser() {
        moteur = new MoteurItineraire(villeRepository, lieuRepository, platRepository,
                Clock.fixed(Instant.parse("2026-12-12T10:00:00Z"), ZoneId.of("Africa/Casablanca")));
        lenient().when(villeRepository.findAllById(org.mockito.ArgumentMatchers.anyIterable()))
                .thenReturn(List.of(marrakech, fes, meknes));
        lenient().when(platRepository.findByVilleId(anyLong())).thenReturn(List.of(plat("Tanjia")));
    }

    private static Ville ville(Long id, String nom) {
        Ville v = new Ville();
        v.setId(id);
        v.setNom(nom);
        return v;
    }

    private static Plat plat(String nom) {
        Plat p = new Plat();
        p.setNom(nom);
        return p;
    }

    private Lieu lieu(CategorieLieu categorie, String nom) {
        Lieu l = new Lieu();
        l.setId(prochainId++);
        l.setCategorie(categorie);
        l.setNom(nom);
        return l;
    }

    private Monument monument(String nom) {
        Monument m = new Monument();
        m.setId(prochainId++);
        m.setNom(nom);
        return m;
    }

    private static CriteresVoyageRequest criteres(Long principale, List<Long> etapes, int duree, Thematique... thematiques) {
        return new CriteresVoyageRequest(principale, etapes, duree, Devise.MAD, Standing.STANDARD,
                TypeCompagnon.COUPLE, Set.of(thematiques), 7000.0);
    }

    private static List<ActiviteProgrammee> activites(Voyage v) {
        return v.getJours().stream().flatMap(j -> j.getActivites().stream()).toList();
    }

    @Test
    void repartitLesJoursEtDonneLeResteALaVillePrincipale() {
        when(lieuRepository.findByVilleIdOrderByIdAsc(anyLong())).thenReturn(List.of());

        Voyage v = moteur.genererItineraire(criteres(1L, List.of(2L, 3L), 7, Thematique.HISTOIRE_PATRIMOINE));

        assertThat(v.getJours()).hasSize(7);
        assertThat(v.getJours()).extracting(j -> j.getVille().getNom())
                .containsExactly("Marrakech", "Marrakech", "Marrakech", "Fès", "Fès", "Meknès", "Meknès");
        assertThat(v.getJours()).extracting(JourItineraire::getNumeroJour).containsExactly(1, 2, 3, 4, 5, 6, 7);
        assertThat(v.getTitre()).isEqualTo("Marrakech, Fès et Meknès · 7 jours");
        assertThat(v.getEtapes()).containsExactly(fes, meknes);
        assertThat(v.getVoyageur()).isNull();
    }

    @Test
    void chaqueJourALesQuatreCreneauxDansLOrdre() {
        when(lieuRepository.findByVilleIdOrderByIdAsc(1L)).thenReturn(List.of(monument("Koutoubia")));

        Voyage v = moteur.genererItineraire(criteres(1L, List.of(), 1, Thematique.HISTOIRE_PATRIMOINE));

        assertThat(v.getJours().get(0).getActivites()).extracting(ActiviteProgrammee::getCreneau)
                .containsExactly("Matin", "Déjeuner", "Après-midi", "Soir");
        assertThat(v.getJours().get(0).getActivites().get(0).getDescription()).isEqualTo("Visite : Koutoubia");
    }

    @Test
    void quatorzeJoursSansRepetitionDeLieuEtAvecDemiJourneesLibres() {
        List<Lieu> lieux = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            lieux.add(monument("Monument " + i));
            lieux.add(lieu(CategorieLieu.MUSEE, "Musée " + i));
            lieux.add(lieu(CategorieLieu.RESTAURANT, "Restaurant " + i));
        }
        when(lieuRepository.findByVilleIdOrderByIdAsc(1L)).thenReturn(lieux);

        Voyage v = moteur.genererItineraire(criteres(1L, List.of(), 14, Thematique.HISTOIRE_PATRIMOINE));

        List<Long> idsUtilises = activites(v).stream().map(ActiviteProgrammee::getLieu).filter(Objects::nonNull)
                .map(Lieu::getId).toList();
        assertThat(idsUtilises).doesNotHaveDuplicates().hasSize(15);
        assertThat(activites(v)).filteredOn(a -> a.getDescription().startsWith("Demi-journée libre"))
                .hasSize(28 - 10);
        assertThat(activites(v)).filteredOn(a -> a.getDescription().startsWith("Déjeuner libre : goûtez Tanjia"))
                .isNotEmpty();
    }

    @Test
    void alterneLesTypesDeVisite() {
        when(lieuRepository.findByVilleIdOrderByIdAsc(1L)).thenReturn(List.of(
                monument("M1"), monument("M2"), lieu(CategorieLieu.JARDIN, "J1"), lieu(CategorieLieu.MUSEE, "Mu1")));

        Voyage v = moteur.genererItineraire(criteres(1L, List.of(), 2, Thematique.EXPERIENCE_COMPLETE));

        assertThat(activites(v)).filteredOn(a -> !a.getCreneau().equals("Déjeuner") && !a.getCreneau().equals("Soir"))
                .extracting(ActiviteProgrammee::getDescription)
                .containsExactly("Visite : M1", "Visite : Mu1", "Balade : J1", "Visite : M2");
    }

    @Test
    void lesMosqueesEtLesThematiquesSansLieuDonnentDesDemiJourneesLibres() {
        when(lieuRepository.findByVilleIdOrderByIdAsc(1L)).thenReturn(List.of(lieu(CategorieLieu.MOSQUEE, "Mosquée")));

        Voyage v = moteur.genererItineraire(criteres(1L, List.of(), 1, Thematique.DESERT_SAHARA));

        assertThat(v.getJours().get(0).getActivites().get(0).getDescription())
                .isEqualTo("Demi-journée libre : excursion vers le désert, à organiser auprès d'un partenaire");
        assertThat(activites(v)).allMatch(a -> a.getLieu() == null);
    }

    @Test
    void unMonumentFermeAuxNonMusulmansSeDecouvreDeLExterieur() {
        Monument qaraouiyine = monument("Mosquée Al Quaraouiyine");
        qaraouiyine.setHoraires("Intérieur réservé aux musulmans ; vue depuis les portes");
        when(lieuRepository.findByVilleIdOrderByIdAsc(1L)).thenReturn(List.of(qaraouiyine));

        Voyage v = moteur.genererItineraire(criteres(1L, List.of(), 1, Thematique.HISTOIRE_PATRIMOINE));

        assertThat(v.getJours().get(0).getActivites().get(0).getDescription())
                .isEqualTo("Découverte de l'extérieur : Mosquée Al Quaraouiyine");
    }

    @Test
    void refuseLesEtapesInvalides() {
        assertThatThrownBy(() -> moteur.genererItineraire(criteres(1L, List.of(1L), 3, Thematique.HISTOIRE_PATRIMOINE)))
                .isInstanceOf(RequeteInvalideException.class).hasMessageContaining("destination principale");
        assertThatThrownBy(() -> moteur.genererItineraire(criteres(1L, List.of(2L, 2L), 5, Thematique.HISTOIRE_PATRIMOINE)))
                .isInstanceOf(RequeteInvalideException.class).hasMessageContaining("qu'une fois");
        assertThatThrownBy(() -> moteur.genererItineraire(criteres(1L, List.of(2L, 3L), 2, Thematique.HISTOIRE_PATRIMOINE)))
                .isInstanceOf(RequeteInvalideException.class).hasMessageContaining("Trop d'étapes");
    }

    @Test
    void refuseUneVilleInconnue() {
        when(villeRepository.findAllById(org.mockito.ArgumentMatchers.anyIterable())).thenReturn(List.of(marrakech));

        assertThatThrownBy(() -> moteur.genererItineraire(criteres(1L, List.of(99L), 3, Thematique.HISTOIRE_PATRIMOINE)))
                .isInstanceOf(RequeteInvalideException.class).hasMessageContaining("99");
    }

    @Test
    void repartirJoursDonneToujoursAuMoinsUnJourParVille() {
        assertThat(MoteurItineraire.repartirJours(14, 3)).containsExactly(6, 4, 4);
        assertThat(MoteurItineraire.repartirJours(1, 1)).containsExactly(1);
        assertThat(MoteurItineraire.repartirJours(4, 4)).containsExactly(1, 1, 1, 1);
    }
}
