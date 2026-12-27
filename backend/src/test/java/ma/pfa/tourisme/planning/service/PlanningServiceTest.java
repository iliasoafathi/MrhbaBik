package ma.pfa.tourisme.planning.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import ma.pfa.tourisme.exploration.dto.VilleDto;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.PlatRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import ma.pfa.tourisme.planning.dto.CriteresVoyageRequest;
import ma.pfa.tourisme.planning.dto.PartageDto;
import ma.pfa.tourisme.planning.dto.VoyageGenereDto;
import ma.pfa.tourisme.planning.dto.VoyageSauvegardeDto;
import ma.pfa.tourisme.planning.entity.ActiviteProgrammee;
import ma.pfa.tourisme.planning.entity.JourItineraire;
import ma.pfa.tourisme.planning.entity.Standing;
import ma.pfa.tourisme.planning.entity.Thematique;
import ma.pfa.tourisme.planning.entity.TypeCompagnon;
import ma.pfa.tourisme.planning.entity.Voyage;
import ma.pfa.tourisme.planning.repository.VoyageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

/** Sauvegarde, consultation, partage et suppression des voyages (EF-18, EF-19). */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PlanningServiceTest {

    private static final String EMAIL = "claire@exemple.ma";

    @Mock
    private MoteurItineraire moteurItineraire;
    @Mock
    private VilleRepository villeRepository;
    @Mock
    private PlatRepository platRepository;
    @Mock
    private VoyageRepository voyageRepository;
    @Mock
    private VoyageurRepository voyageurRepository;

    private PlanningService service;
    private Voyageur claire;

    @BeforeEach
    void preparer() {
        service = new PlanningService(moteurItineraire, new ServiceBudget(), villeRepository, platRepository,
                voyageRepository, voyageurRepository);
        claire = new Voyageur();
        claire.setId(1L);
        claire.setEmail(EMAIL);
        when(voyageurRepository.findByEmail(EMAIL)).thenReturn(Optional.of(claire));
        when(platRepository.findByVilleIdInOrderByVilleNomAscNomAsc(anyCollection())).thenReturn(List.of());
    }

    private static Ville ville(long id, String nom) {
        Ville v = new Ville();
        v.setId(id);
        v.setNom(nom);
        return v;
    }

    private static final CriteresVoyageRequest CRITERES = new CriteresVoyageRequest(1L, List.of(3L, 2L), 3,
            Devise.MAD, Standing.STANDARD, TypeCompagnon.COUPLE, Set.of(Thematique.HISTOIRE_PATRIMOINE), 3000.0);

    /** Marrakech, puis Essaouira (id 3), puis Agadir (id 2) : l'ordre des jours donne l'ordre des étapes. */
    private static Voyage voyage() {
        Ville marrakech = ville(1, "Marrakech");
        Ville agadir = ville(2, "Agadir");
        Ville essaouira = ville(3, "Essaouira");
        Voyage v = new Voyage();
        v.setTitre("Séjour");
        v.setDureeJours(3);
        v.setDevise(Devise.MAD);
        v.setStanding(Standing.STANDARD);
        v.setCompagnons(TypeCompagnon.COUPLE);
        v.setThematiques(Set.of(Thematique.HISTOIRE_PATRIMOINE));
        v.setBudgetGlobal(3000);
        v.setDateCreation(LocalDateTime.of(2026, 12, 1, 10, 0));
        v.setDestinationPrincipale(marrakech);
        // Ensemble dans le désordre, comme une collection rechargée depuis la base.
        v.setEtapes(new LinkedHashSet<>(List.of(agadir, essaouira)));
        int numero = 1;
        for (Ville ville : List.of(marrakech, essaouira, agadir)) {
            JourItineraire j = new JourItineraire();
            j.setNumeroJour(numero++);
            j.setVille(ville);
            ActiviteProgrammee a = new ActiviteProgrammee();
            a.setOrdre(1);
            a.setCreneau("Déjeuner");
            a.setCoutEstime(123);
            j.ajouterActivite(a);
            v.ajouterJour(j);
        }
        return v;
    }

    @Test
    void sauvegarderRegenereLeVoyageEtLeRattacheAuVoyageurDuJeton() {
        when(moteurItineraire.genererItineraire(CRITERES)).thenReturn(voyage());
        when(voyageRepository.save(any())).thenAnswer(i -> {
            Voyage v = i.getArgument(0);
            v.setId(10L);
            return v;
        });

        VoyageSauvegardeDto dto = service.sauvegarder(EMAIL, CRITERES);

        ArgumentCaptor<Voyage> sauve = ArgumentCaptor.forClass(Voyage.class);
        verify(voyageRepository).save(sauve.capture());
        assertThat(sauve.getValue().getVoyageur()).isSameAs(claire);
        assertThat(dto.id()).isEqualTo(10L);
        assertThat(dto.estPartage()).isFalse();
        assertThat(dto.lienPartage()).isNull();
        assertThat(dto.programme().jours()).hasSize(3);
        assertThat(dto.programme().budget().budgetGlobal()).isEqualTo(3000);
    }

    @Test
    void sauvegarderSansCompteVoyageurEchoue() {
        when(voyageurRepository.findByEmail("admin@exemple.ma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sauvegarder("admin@exemple.ma", CRITERES))
                .isInstanceOf(RessourceIntrouvableException.class);
        verify(voyageRepository, never()).save(any());
    }

    @Test
    void consulterRenvoieToutLeProgrammeAvecLesEtapesDansLOrdreDuParcours() {
        Voyage v = voyage();
        v.setId(10L);
        when(voyageRepository.findByIdAndVoyageurId(10L, 1L)).thenReturn(Optional.of(v));

        VoyageSauvegardeDto dto = service.consulter(EMAIL, 10L);

        assertThat(dto.programme().etapes()).extracting(VilleDto::nom).containsExactly("Essaouira", "Agadir");
        assertThat(dto.programme().jours()).allSatisfy(j -> assertThat(j.activites()).hasSize(1));
        // Coûts déjà répartis à la sauvegarde : la consultation ne les recalcule pas.
        assertThat(dto.programme().jours().get(0).coutJour()).isEqualTo(123);
        // Copie détachée de la collection de l'entité, lisible après la fin de la transaction.
        assertThat(dto.programme().thematiques()).isNotSameAs(v.getThematiques())
                .containsExactlyInAnyOrderElementsOf(v.getThematiques());
    }

    @Test
    void leVoyageDUnAutreVoyageurEstIntrouvable() {
        when(voyageRepository.findByIdAndVoyageurId(99L, 1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consulter(EMAIL, 99L)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.partager(EMAIL, 99L)).isInstanceOf(RessourceIntrouvableException.class);
        assertThatThrownBy(() -> service.supprimer(EMAIL, 99L)).isInstanceOf(RessourceIntrouvableException.class);
        verify(voyageRepository, never()).delete(any());
    }

    @Test
    void partagerCreeUnLienUniqueEtLeRenvoieAChaqueAppel() {
        Voyage v = voyage();
        when(voyageRepository.findByIdAndVoyageurId(10L, 1L)).thenReturn(Optional.of(v));

        PartageDto premier = service.partager(EMAIL, 10L);
        PartageDto second = service.partager(EMAIL, 10L);

        assertThat(premier.lienPartage()).hasSize(36);
        assertThat(second).isEqualTo(premier);
        assertThat(v.getEstPartage()).isTrue();
    }

    @Test
    void supprimerSupprimeLeVoyageDuVoyageur() {
        Voyage v = voyage();
        when(voyageRepository.findByIdAndVoyageurId(10L, 1L)).thenReturn(Optional.of(v));

        service.supprimer(EMAIL, 10L);

        verify(voyageRepository).delete(v);
    }

    @Test
    void unLienPartageInconnuOuNonPartageEstIntrouvable() {
        when(voyageRepository.findByLienPartageAndEstPartageTrue("inconnu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.consulterPartage("inconnu")).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void unLienPartageDonneLeProgrammeSeul() {
        Voyage v = voyage();
        String lien = v.partager();
        when(voyageRepository.findByLienPartageAndEstPartageTrue(lien)).thenReturn(Optional.of(v));

        VoyageGenereDto programme = service.consulterPartage(lien);

        assertThat(programme.titre()).isEqualTo("Séjour");
        assertThat(programme.jours()).hasSize(3);
    }
}
