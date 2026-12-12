package ma.pfa.tourisme.planning.service;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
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
import ma.pfa.tourisme.planning.dto.PlatDto;
import ma.pfa.tourisme.planning.dto.VoyageGenereDto;
import ma.pfa.tourisme.planning.entity.Voyage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Génération d'un itinéraire (EF-12 à EF-17) : moteur, puis budget, puis plats de la région. Aucune sauvegarde. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlanningService {

    private final MoteurItineraire moteurItineraire;
    private final ServiceBudget serviceBudget;
    private final VilleRepository villeRepository;
    private final PlatRepository platRepository;

    public VoyageGenereDto generer(CriteresVoyageRequest criteres) {
        Voyage voyage = moteurItineraire.genererItineraire(criteres);
        BudgetDto budget = serviceBudget.calculer(voyage);
        List<Ville> villes = Stream.concat(Stream.of(voyage.getDestinationPrincipale()), voyage.getEtapes().stream())
                .toList();
        return new VoyageGenereDto(
                voyage.getTitre(),
                voyage.getDureeJours(),
                voyage.getDevise(),
                voyage.getStanding(),
                voyage.getCompagnons(),
                voyage.getThematiques(),
                versDto(voyage.getDestinationPrincipale()),
                voyage.getEtapes().stream().map(PlanningService::versDto).toList(),
                budget,
                voyage.getJours().stream().map(j -> new JourItineraireDto(j.getNumeroJour(), j.getTitre(),
                        versDto(j.getVille()), ServiceBudget.arrondir(j.calculerCoutJour()),
                        j.getActivites().stream().map(a -> new ActiviteProgrammeeDto(a.getOrdre(), a.getCreneau(),
                                a.getDescription(), a.getCoutEstime(), a.getLieu() == null, versDto(a.getLieu())))
                                .toList()))
                        .toList(),
                platsDeLaRegion(villes));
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
        return new VilleDto(v.getId(), v.getNom(), v.getRegion());
    }

    private static LieuProgrammeDto versDto(Lieu l) {
        if (l == null) {
            return null;
        }
        return new LieuProgrammeDto(l.getId(), l.getNom(), l.getCategorie(), l instanceof Monument, l.getAdresse(),
                l.getHoraires(), l.getLatitude(), l.getLongitude());
    }
}
