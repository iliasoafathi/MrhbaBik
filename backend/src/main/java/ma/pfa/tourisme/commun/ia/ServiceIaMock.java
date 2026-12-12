package ma.pfa.tourisme.commun.ia;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import ma.pfa.tourisme.avis.entity.Sentiment;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Réponses factices et déterministes, pour développer sans lancer service-ia
 * (profils « dev,mock ») : premier candidat reconnu, sentiment déduit de quelques mots.
 */
@Component
@Profile("mock")
public class ServiceIaMock implements ServiceIa {

    private static final List<String> MOTS_NEGATIFS =
            List.of("déçu", "decu", "sale", "cher", "mauvais", "nul", "horrible", "éviter");
    private static final List<String> MOTS_POSITIFS =
            List.of("magnifique", "superbe", "beau", "belle", "excellent", "génial", "adoré", "recommande");

    @Override
    public Optional<ResultatReconnaissance> reconnaitre(byte[] image, List<CandidatMonument> candidats) {
        return Optional.of(candidats.isEmpty()
                ? new ResultatReconnaissance(null, 0)
                : new ResultatReconnaissance(candidats.get(0).code(), 0.92));
    }

    @Override
    public Optional<ResultatSentiment> analyserSentiment(String texte) {
        List<String> mots = Stream.of(texte.toLowerCase(Locale.ROOT).split("[^\\p{L}]+")).toList();
        if (mots.stream().anyMatch(MOTS_NEGATIFS::contains)) {
            return Optional.of(new ResultatSentiment(Sentiment.NEGATIF, 0.9));
        }
        if (mots.stream().anyMatch(MOTS_POSITIFS::contains)) {
            return Optional.of(new ResultatSentiment(Sentiment.POSITIF, 0.9));
        }
        return Optional.of(new ResultatSentiment(Sentiment.NEUTRE, 0.7));
    }
}
