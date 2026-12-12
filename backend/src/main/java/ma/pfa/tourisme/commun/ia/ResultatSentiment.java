package ma.pfa.tourisme.commun.ia;

import ma.pfa.tourisme.avis.entity.Sentiment;

/** Sentiment d'un avis et sa probabilité, entre 0 et 1. */
public record ResultatSentiment(Sentiment sentiment, double score) {
}
