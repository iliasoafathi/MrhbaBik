package ma.pfa.tourisme.avis.service;

import java.util.List;
import java.util.Optional;
import ma.pfa.tourisme.avis.entity.Avis;
import ma.pfa.tourisme.avis.repository.AvisRepository;
import ma.pfa.tourisme.commun.ia.ResultatSentiment;
import ma.pfa.tourisme.commun.ia.ServiceIa;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Complète le sentiment des avis publiés pendant une panne de service-ia, par petits lots.
 * Le lot s'arrête au premier échec : si l'IA est toujours indisponible, un seul appel est tenté par passage.
 * Le passage suivant reprend après l'avis en échec, pour qu'un texte refusé par l'IA ne bloque pas les autres.
 */
@Component
public class ReanalyseAvis {

    private static final Logger LOG = LoggerFactory.getLogger(ReanalyseAvis.class);

    private final AvisRepository avisRepository;
    private final ServiceIa serviceIa;
    private final int tailleLot;
    /** Dernier avis essayé ; 0 = reprendre du début. Une seule exécution à la fois (fixedDelay). */
    private volatile long dernierId;

    public ReanalyseAvis(AvisRepository avisRepository, ServiceIa serviceIa,
                         @Value("${app.avis.reanalyse.taille-lot}") int tailleLot) {
        this.avisRepository = avisRepository;
        this.serviceIa = serviceIa;
        this.tailleLot = tailleLot;
    }

    @Scheduled(fixedDelayString = "${app.avis.reanalyse.intervalle}",
            initialDelayString = "${app.avis.reanalyse.intervalle}")
    public void reanalyser() {
        int analyses = 0;
        for (Avis avis : lotSuivant()) {
            dernierId = avis.getId();
            Optional<ResultatSentiment> resultat = serviceIa.analyserSentiment(avis.getTexte());
            if (resultat.isEmpty()) {
                LOG.info("Réanalyse des avis interrompue : pas de réponse de l'IA, nouvel essai au prochain passage");
                break;
            }
            analyses += avisRepository.enregistrerSentiment(avis.getId(), avis.getTexte(),
                    resultat.get().sentiment(), resultat.get().score());
        }
        if (analyses > 0) {
            LOG.info("Réanalyse des avis : {} avis complété(s)", analyses);
        }
    }

    private List<Avis> lotSuivant() {
        List<Avis> lot = apres(dernierId);
        if (lot.isEmpty() && dernierId > 0) {
            dernierId = 0;
            lot = apres(0);
        }
        return lot;
    }

    private List<Avis> apres(long id) {
        return avisRepository.findBySentimentIsNullAndIdGreaterThanOrderByIdAsc(id, Limit.of(tailleLot));
    }
}
