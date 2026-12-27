package ma.pfa.tourisme.avis.dto;

import java.util.Map;
import ma.pfa.tourisme.avis.entity.Sentiment;

/**
 * Statistiques des sentiments (EF-33).
 *
 * @param sentiments  nombre d'avis pour chacun des trois sentiments, toujours présents
 * @param nonAnalyses avis en attente d'analyse
 * @param total       tous les avis de la sélection
 */
public record StatistiquesAvisDto(Map<Sentiment, Integer> sentiments, int nonAnalyses, int total) {
}
