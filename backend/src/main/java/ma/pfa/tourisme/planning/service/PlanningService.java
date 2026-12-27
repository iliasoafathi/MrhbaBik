package ma.pfa.tourisme.planning.service;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.compte.entity.Voyageur;
import ma.pfa.tourisme.compte.repository.VoyageurRepository;
import ma.pfa.tourisme.exploration.dto.VilleDto;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.PlatRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import ma.pfa.tourisme.planning.dto.ActiviteProgrammeeDto;
import ma.pfa.tourisme.planning.dto.BudgetDto;
import ma.pfa.tourisme.planning.dto.CriteresVoyageRequest;
import ma.pfa.tourisme.planning.dto.JourItineraireDto;
import ma.pfa.tourisme.planning.dto.LieuProgrammeDto;
import ma.pfa.tourisme.planning.dto.PartageDto;
import ma.pfa.tourisme.planning.dto.PlatDto;
import ma.pfa.tourisme.planning.dto.VoyageGenereDto;
import ma.pfa.tourisme.planning.dto.VoyageResumeDto;
import ma.pfa.tourisme.planning.dto.VoyageSauvegardeDto;
import ma.pfa.tourisme.planning.entity.JourItineraire;
import ma.pfa.tourisme.planning.entity.Thematique;
import ma.pfa.tourisme.planning.entity.Voyage;
import ma.pfa.tourisme.planning.repository.VoyageRepository;
import org.hibernate.Hibernate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Planification (M2) : génération d'un itinéraire (EF-12 à EF-17, publique, sans sauvegarde), puis
 * sauvegarde, consultation, partage et suppression des voyages du voyageur connecté (EF-18, EF-19).
 * Toutes les opérations sur un voyage sauvegardé filtrent sur son propriétaire.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlanningService {

    private final MoteurItineraire moteurItineraire;
    private final ServiceBudget serviceBudget;
    private final VilleRepository villeRepository;
    private final PlatRepository platRepository;
    private final VoyageRepository voyageRepository;
    private final VoyageurRepository voyageurRepository;

    public VoyageGenereDto generer(CriteresVoyageRequest criteres) {
        Voyage voyage = moteurItineraire.genererItineraire(criteres);
        BudgetDto budget = serviceBudget.calculer(voyage);
        return versProgramme(voyage, budget);
    }

    /** EF-18 : régénère le voyage à partir des critères (rien n'est repris du client) et le rattache au voyageur. */
    @Transactional
    public VoyageSauvegardeDto sauvegarder(String email, CriteresVoyageRequest criteres) {
        Voyageur voyageur = voyageurRepository.findByEmail(email)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte voyageur introuvable."));
        Voyage voyage = moteurItineraire.genererItineraire(criteres);
        BudgetDto budget = serviceBudget.calculer(voyage);
        voyage.setVoyageur(voyageur);
        return versSauvegarde(voyageRepository.save(voyage), budget);
    }

    /** EF-19 : voyages du voyageur connecté. */
    public Page<VoyageResumeDto> mesVoyages(String email, Pageable pageable) {
        return voyageRepository.findByVoyageurId(idVoyageur(email), pageable)
                .map(v -> new VoyageResumeDto(v.getId(), v.getTitre(), v.getDureeJours(),
                        versDto(v.getDestinationPrincipale()), v.getBudgetGlobal(), v.getDevise(),
                        v.getDateCreation(), Boolean.TRUE.equals(v.getEstPartage())));
    }

    /** EF-19 : détail complet en une seule réponse (consultation hors-ligne). */
    public VoyageSauvegardeDto consulter(String email, Long id) {
        Voyage voyage = charger(email, id);
        return versSauvegarde(voyage, serviceBudget.resumer(voyage));
    }

    @Transactional
    public PartageDto partager(String email, Long id) {
        return new PartageDto(charger(email, id).partager());
    }

    @Transactional
    public void supprimer(String email, Long id) {
        voyageRepository.delete(charger(email, id));
    }

    /** Lecture seule et publique d'un voyage partagé : aucune information sur son propriétaire. */
    public VoyageGenereDto consulterPartage(String lienPartage) {
        Voyage voyage = voyageRepository.findByLienPartageAndEstPartageTrue(lienPartage)
                .orElseThrow(() -> new RessourceIntrouvableException("Voyage partagé introuvable."));
        return versProgramme(voyage, serviceBudget.resumer(voyage));
    }

    /** Le voyage d'un autre voyageur est traité comme inexistant (404), pour ne pas révéler qu'il existe. */
    private Voyage charger(String email, Long id) {
        return voyageRepository.findByIdAndVoyageurId(id, idVoyageur(email))
                .orElseThrow(() -> new RessourceIntrouvableException("Voyage introuvable."));
    }

    private Long idVoyageur(String email) {
        return voyageurRepository.findByEmail(email).map(Voyageur::getId)
                .orElseThrow(() -> new RessourceIntrouvableException("Compte voyageur introuvable."));
    }

    private VoyageSauvegardeDto versSauvegarde(Voyage voyage, BudgetDto budget) {
        return new VoyageSauvegardeDto(voyage.getId(), voyage.getDateCreation(),
                Boolean.TRUE.equals(voyage.getEstPartage()), voyage.getLienPartage(), versProgramme(voyage, budget));
    }

    private VoyageGenereDto versProgramme(Voyage voyage, BudgetDto budget) {
        List<Ville> etapes = etapesOrdonnees(voyage);
        List<Ville> villes = Stream.concat(Stream.of(voyage.getDestinationPrincipale()), etapes.stream()).toList();
        // Copie dans la transaction : la collection Hibernate ne peut plus être lue à la sérialisation JSON.
        Set<Thematique> thematiques = EnumSet.noneOf(Thematique.class);
        thematiques.addAll(voyage.getThematiques());
        return new VoyageGenereDto(
                voyage.getTitre(),
                voyage.getDureeJours(),
                voyage.getDevise(),
                voyage.getStanding(),
                voyage.getCompagnons(),
                thematiques,
                versDto(voyage.getDestinationPrincipale()),
                etapes.stream().map(PlanningService::versDto).toList(),
                budget,
                voyage.getJours().stream().map(j -> new JourItineraireDto(j.getNumeroJour(), j.getTitre(),
                        versDto(j.getVille()), ServiceBudget.arrondir(j.calculerCoutJour()),
                        j.getActivites().stream().map(a -> new ActiviteProgrammeeDto(a.getOrdre(), a.getCreneau(),
                                a.getDescription(), a.getCoutEstime(), a.getLieu() == null, versDto(a.getLieu())))
                                .toList()))
                        .toList(),
                platsDeLaRegion(villes));
    }

    /**
     * Les étapes sont stockées sans ordre : on les remet dans l'ordre du parcours, c'est-à-dire celui du
     * premier jour passé dans chaque ville.
     */
    private static List<Ville> etapesOrdonnees(Voyage voyage) {
        List<Long> parcours = voyage.getJours().stream().map(JourItineraire::getVille).map(Ville::getId).toList();
        return voyage.getEtapes().stream()
                .sorted(Comparator.comparingInt(v -> {
                    int index = parcours.indexOf(v.getId());
                    return index < 0 ? Integer.MAX_VALUE : index;
                }))
                .toList();
    }

    /** Plats des villes du voyage et des autres villes de leurs régions (EF-17). */
    private List<PlatDto> platsDeLaRegion(List<Ville> villes) {
        Set<Long> ids = new HashSet<>();
        villes.forEach(v -> ids.add(v.getId()));
        List<String> regions = villes.stream().map(Ville::getRegion).filter(Objects::nonNull).distinct().toList();
        if (!regions.isEmpty()) {
            villeRepository.findByRegionIn(regions).forEach(v -> ids.add(v.getId()));
        }
        return platRepository.findByVilleIdInOrderByVilleNomAscNomAsc(ids).stream()
                .map(p -> new PlatDto(p.getId(), p.getNom(), p.getDescription(), p.getImageUrl(), p.getVille().getNom()))
                .toList();
    }

    private static VilleDto versDto(Ville v) {
        return VilleDto.de(v);
    }

    private static LieuProgrammeDto versDto(Lieu lieu) {
        if (lieu == null) {
            return null;
        }
        // Lieu rechargé depuis la base : proxy paresseux, à déballer pour reconnaître un Monument.
        Lieu l = (Lieu) Hibernate.unproxy(lieu);
        return new LieuProgrammeDto(l.getId(), l.getNom(), l.getCategorie(), l instanceof Monument, l.getAdresse(),
                l.getHoraires(), l.getLatitude(), l.getLongitude());
    }
}
