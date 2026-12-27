package ma.pfa.tourisme.avis.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.avis.dto.AvisAdminDto;
import ma.pfa.tourisme.avis.dto.CompteSentiment;
import ma.pfa.tourisme.avis.dto.LieuAvecAvisDto;
import ma.pfa.tourisme.avis.dto.StatistiquesAvisDto;
import ma.pfa.tourisme.avis.entity.Avis;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.exploration.repository.LieuRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Consultation des avis par l'administrateur (EF-32, EF-33) : lecture seule. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AvisAdminService {

    private static final LocalDate ORIGINE = LocalDate.of(1900, 1, 1);
    private static final LocalDate HORIZON = LocalDate.of(9999, 12, 30);

    private final AvisRepository avisRepository;
    private final LieuRepository lieuRepository;

    /** EF-32 : du plus récent au plus ancien. */
    public Page<AvisAdminDto> consulterAvis(Sentiment sentiment, int page, int taille) {
        PageRequest pagination = PageRequest.of(Math.max(page, 0),
                Math.min(Math.max(taille, 1), AvisService.TAILLE_MAX), Sort.by(Sort.Direction.DESC, "date", "id"));
        Page<Avis> avis = sentiment == null
                ? avisRepository.findAvecLieuBy(pagination)
                : avisRepository.findAvecLieuBySentiment(sentiment, pagination);
        return avis.map(AvisAdminDto::depuis);
    }

    /**
     * EF-33 : tous les critères sont facultatifs ; les deux jours de la période sont inclus.
     */
    public StatistiquesAvisDto consulterStatistiquesAvis(Long lieuId, LocalDate debut, LocalDate fin) {
        if (debut != null && fin != null && fin.isBefore(debut)) {
            throw new RequeteInvalideException("La fin de la période doit suivre son début.");
        }
        if (lieuId != null && !lieuRepository.existsById(lieuId)) {
            throw new RessourceIntrouvableException("Lieu introuvable.");
        }
        LocalDateTime de = borner(debut == null ? ORIGINE : debut).atStartOfDay();
        LocalDateTime a = borner(fin == null ? HORIZON : fin).plusDays(1).atStartOfDay();

        Map<Sentiment, Integer> sentiments = new EnumMap<>(Sentiment.class);
        for (Sentiment s : Sentiment.values()) {
            sentiments.put(s, 0);
        }
        int nonAnalyses = 0;
        int total = 0;
        for (CompteSentiment c : avisRepository.compterParSentiment(lieuId, de, a)) {
            int nombre = c.nombre().intValue();
            total += nombre;
            if (c.sentiment() == null) {
                nonAnalyses = nombre;
            } else {
                sentiments.put(c.sentiment(), nombre);
            }
        }
        return new StatistiquesAvisDto(sentiments, nonAnalyses, total);
    }

    public List<LieuAvecAvisDto> lieuxAvecAvis() {
        return avisRepository.lieuxAvecAvis();
    }

    private static LocalDate borner(LocalDate jour) {
        if (jour.isBefore(ORIGINE)) {
            return ORIGINE;
        }
        return jour.isAfter(HORIZON) ? HORIZON : jour;
    }
}
