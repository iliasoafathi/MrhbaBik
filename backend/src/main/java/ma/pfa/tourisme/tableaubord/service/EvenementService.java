package ma.pfa.tourisme.tableaubord.service;

import java.time.Clock;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.entity.EvenementCulturel;
import ma.pfa.tourisme.exploration.repository.EvenementCulturelRepository;
import ma.pfa.tourisme.tableaubord.dto.EvenementDto;
import ma.pfa.tourisme.tableaubord.dto.EvenementResumeDto;
import ma.pfa.tourisme.tableaubord.dto.VilleDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Actualités culturelles (EF-11) : événements en cours ou à venir, et détail d'un événement. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EvenementService {

    static final int TAILLE_MAX = 50;

    private final EvenementCulturelRepository evenementCulturelRepository;
    private final Clock horloge;

    /** {@code villeId} null : toutes les villes. */
    public Page<EvenementResumeDto> listerAVenir(Long villeId, int page, int taille) {
        PageRequest pagination = PageRequest.of(Math.max(page, 0), Math.min(Math.max(taille, 1), TAILLE_MAX));
        return evenementCulturelRepository.trouverAVenir(LocalDate.now(horloge), villeId, pagination)
                .map(e -> new EvenementResumeDto(e.getId(), e.getTitre(), e.getDateDebut(), e.getDateFin(),
                        e.getVille() == null ? null : e.getVille().getNom()));
    }

    public EvenementDto consulter(Long id) {
        EvenementCulturel e = evenementCulturelRepository.findWithVilleById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Événement introuvable."));
        VilleDto ville = e.getVille() == null ? null
                : new VilleDto(e.getVille().getId(), e.getVille().getNom(), e.getVille().getRegion());
        return new EvenementDto(e.getId(), e.getTitre(), e.getDescription(), e.getDateDebut(), e.getDateFin(), ville);
    }
}
