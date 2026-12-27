package ma.pfa.tourisme.avis.dto;

import ma.pfa.tourisme.avis.entity.Sentiment;

/** Ligne du comptage des avis par sentiment ; sentiment null pour les avis non analysés. */
public record CompteSentiment(Sentiment sentiment, Long nombre) {
}
