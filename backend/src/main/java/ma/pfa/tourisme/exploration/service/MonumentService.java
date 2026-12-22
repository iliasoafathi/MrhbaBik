package ma.pfa.tourisme.exploration.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.commun.geo.Position;
import ma.pfa.tourisme.exploration.dto.FicheMonumentDto;
import ma.pfa.tourisme.exploration.dto.MonumentProcheDto;
import ma.pfa.tourisme.exploration.entity.FicheCulturelle;
import ma.pfa.tourisme.exploration.entity.Monument;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import ma.pfa.tourisme.exploration.repository.LieuRepository.LieuProche;
import ma.pfa.tourisme.exploration.repository.MonumentRepository;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import ma.pfa.tourisme.exploration.service.MonumentsProches.MonumentProche;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Monuments autour du visiteur et fiche culturelle (EF-26, EF-27). Consultation publique. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MonumentService {

    /** Rayon du filtre GPS avant l'appel à l'IA. */
    static final int RAYON_METRES = 1_000;
    /** Au-delà, la ville la plus proche n'a plus de rapport avec la photo : recherche manuelle. */
    static final int DISTANCE_MAX_VILLE_METRES = 50_000;
    /** Nombre de candidats accepté par service-ia. */
    static final int MAX_MONUMENTS = 50;

    private final MonumentRepository monumentRepository;
    private final LieuRepository lieuRepository;
    private final VilleRepository villeRepository;
    private final Clock horloge;

    /**
     * Avec une position : monuments à moins de 1 km, sinon ceux de la ville la plus proche (à 50 km au plus).
     * Sans position : tous ceux de la ville choisie, car beaucoup sont à plus de 1 km de son centre.
     * Les villes sont chargées : le résultat est utilisable hors transaction.
     */
    public MonumentsProches rechercherMonumentsProches(Double latitude, Double longitude, Long villeId) {
        Optional<Position> position = Position.de(latitude, longitude);
        if (position.isPresent()) {
            return autourDe(position.get());
        }
        if (villeId == null) {
            throw new RequeteInvalideException("Indiquez une position (latitude et longitude) ou une ville.");
        }
        if (!villeRepository.existsById(villeId)) {
            throw new RessourceIntrouvableException("Ville introuvable.");
        }
        return new MonumentsProches(deLaVille(villeId).stream().map(m -> new MonumentProche(m, null)).toList());
    }

    private MonumentsProches autourDe(Position position) {
        List<Long> ids = lieuRepository.trouverAProximite(position.latitude(), position.longitude(), RAYON_METRES,
                null, true, PageRequest.of(0, MAX_MONUMENTS)).map(LieuProche::getId).getContent();
        List<Monument> monuments = ids.isEmpty()
                ? villeRepository.trouverLaPlusProche(position.latitude(), position.longitude())
                        .filter(v -> position.distanceMetres(v.getLatitude(), v.getLongitude())
                                <= DISTANCE_MAX_VILLE_METRES)
                        .map(v -> deLaVille(v.getId()))
                        .orElse(List.of())
                : monumentRepository.findAvecVilleByIdIn(ids);
        return new MonumentsProches(monuments.stream()
                .map(m -> new MonumentProche(m,
                        (int) Math.round(m.calculerDistance(position.latitude(), position.longitude()))))
                .sorted(Comparator.comparing(MonumentProche::distanceMetres))
                .toList());
    }

    private List<Monument> deLaVille(Long villeId) {
        return monumentRepository.findAvecVilleByVilleIdOrderByNomAsc(villeId, Limit.of(MAX_MONUMENTS));
    }

    public FicheMonumentDto getFicheMonument(Long id) {
        return versFiche(monumentRepository.findAvecVilleById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Monument introuvable.")));
    }

    public FicheMonumentDto versFiche(Monument m) {
        FicheCulturelle fiche = m.getFicheCulturelle();
        return new FicheMonumentDto(m.getId(), m.getNom(), m.getVille().getNom(), m.getAdresse(), m.getLatitude(),
                m.getLongitude(), fiche.histoire(), fiche.epoque(), fiche.styleArchitectural(), m.getHoraires(),
                Horaires.statut(m.getHoraires(), LocalDateTime.now(horloge)));
    }

    public List<MonumentProcheDto> versDtos(MonumentsProches proches) {
        LocalDateTime maintenant = LocalDateTime.now(horloge);
        return proches.liste().stream()
                .map(p -> new MonumentProcheDto(p.monument().getId(), p.monument().getNom(),
                        p.monument().getVille().getNom(), p.distanceMetres(),
                        Horaires.statut(p.monument().getHoraires(), maintenant)))
                .toList();
    }
}
