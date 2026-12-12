package ma.pfa.tourisme.commun.ia;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import ma.pfa.tourisme.avis.entity.Sentiment;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ServiceIaMockTest {

    private final ServiceIaMock mock = new ServiceIaMock();

    @Test
    void reconnaitLePremierCandidat() {
        List<CandidatMonument> candidats = List.of(new CandidatMonument("TOUR_HASSAN", "Tour Hassan", "Rabat"),
                new CandidatMonument("KASBAH_OUDAYAS", "Kasbah des Oudayas", "Rabat"));

        assertThat(mock.reconnaitre(new byte[0], candidats)).contains(new ResultatReconnaissance("TOUR_HASSAN", 0.92));
        assertThat(mock.reconnaitre(new byte[0], List.of())).contains(new ResultatReconnaissance(null, 0));
    }

    @ParameterizedTest
    @CsvSource({"Magnifique palais !, POSITIF", "Trop cher et sale., NEGATIF", "Le musée ouvre à 9 h., NEUTRE",
            "Une salle de prière, NEUTRE"})
    void deduitLeSentimentDeQuelquesMots(String texte, Sentiment attendu) {
        assertThat(mock.analyserSentiment(texte)).hasValueSatisfying(
                r -> assertThat(r.sentiment()).isEqualTo(attendu));
    }

    @Test
    void leProfilChoisitLImplementation() {
        ApplicationContextRunner contexte = new ApplicationContextRunner()
                .withUserConfiguration(ServiceIaClient.class, ServiceIaMock.class)
                .withPropertyValues("app.ia.url=http://localhost:8000");

        contexte.run(c -> assertThat(c).getBean(ServiceIa.class).isInstanceOf(ServiceIaClient.class));
        contexte.withPropertyValues("spring.profiles.active=mock")
                .run(c -> assertThat(c).getBean(ServiceIa.class).isInstanceOf(ServiceIaMock.class));
    }
}
