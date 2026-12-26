package ma.pfa.tourisme.commun.ia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.SocketTimeoutException;
import java.util.List;
import java.util.stream.Stream;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.ResponseCreator;
import org.springframework.web.client.RestClient;

class ServiceIaClientTest {

    private static final String URL = "http://service-ia:8000";
    private static final byte[] PHOTO = {1, 2, 3};
    private static final List<CandidatMonument> CANDIDATS =
            List.of(new CandidatMonument("KOUTOUBIA", "Mosquée Koutoubia", "Marrakech", 250));

    private MockRestServiceServer serveur;
    private ServiceIaClient client;

    @BeforeEach
    void initialiser() {
        RestClient.Builder builder = RestClient.builder().baseUrl(URL);
        serveur = MockRestServiceServer.bindTo(builder).build();
        client = new ServiceIaClient(builder.build());
    }

    @Test
    void reconnaitreEnvoieLaPhotoEtLesCandidats() {
        serveur.expect(requestTo(URL + "/recognize"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().contentTypeCompatibleWith(MediaType.MULTIPART_FORM_DATA))
                .andExpect(content().string(allOf(
                        containsString("name=\"image\"; filename=\"photo\""),
                        containsString("name=\"candidats\""),
                        containsString("\"code\":\"KOUTOUBIA\""),
                        containsString("\"distanceMetres\":250"))))
                .andRespond(withSuccess("{\"codeMonument\":\"KOUTOUBIA\",\"scoreConfiance\":0.87}",
                        MediaType.APPLICATION_JSON));

        assertThat(client.reconnaitre(PHOTO, CANDIDATS)).contains(new ResultatReconnaissance("KOUTOUBIA", 0.87));
        serveur.verify();
    }

    @Test
    void unMonumentNonReconnuNEstPasUnePanne() {
        serveur.expect(requestTo(URL + "/recognize")).andRespond(
                withSuccess("{\"codeMonument\":null,\"scoreConfiance\":0.31,\"monumentProche\":\"Bab Agnaou Gate\"}",
                        MediaType.APPLICATION_JSON));  // monumentProche : champ optionnel, encore ignoré

        assertThat(client.reconnaitre(PHOTO, CANDIDATS)).contains(new ResultatReconnaissance(null, 0.31));
    }

    @Test
    void sansCandidatLeServiceNEstPasAppele() {
        assertThat(client.reconnaitre(PHOTO, List.of())).contains(new ResultatReconnaissance(null, 0));
        serveur.verify();
    }

    @Test
    void analyserSentimentLitLaReponse() {
        serveur.expect(requestTo(URL + "/sentiment"))
                .andExpect(jsonPath("$.texte").value("Très déçu"))
                .andRespond(withSuccess("{\"sentiment\":\"NEGATIF\",\"score\":0.95}", MediaType.APPLICATION_JSON));

        assertThat(client.analyserSentiment("Très déçu")).contains(new ResultatSentiment(Sentiment.NEGATIF, 0.95));
        serveur.verify();
    }

    static Stream<ResponseCreator> pannes() {
        return Stream.of(
                withServerError(),
                withException(new SocketTimeoutException("Read timed out")),
                withSuccess("pas du json", MediaType.APPLICATION_JSON),
                withSuccess("<html></html>", MediaType.TEXT_HTML),
                withSuccess("{\"sentiment\":\"JOYEUX\"}", MediaType.APPLICATION_JSON),
                withSuccess("{}", MediaType.APPLICATION_JSON));
    }

    @ParameterizedTest
    @MethodSource("pannes")
    void unePanneDonneUnResultatVide(ResponseCreator panne) {
        serveur.expect(requestTo(URL + "/recognize")).andRespond(panne);
        serveur.expect(requestTo(URL + "/sentiment")).andRespond(panne);

        assertThat(client.reconnaitre(PHOTO, CANDIDATS)).isEmpty();
        assertThat(client.analyserSentiment("Belle visite")).isEmpty();
    }

    @Test
    void unePhotoRefuseeNEstPasUnePanne() {
        serveur.expect(requestTo(URL + "/recognize")).andRespond(withBadRequest());

        assertThatThrownBy(() -> client.reconnaitre(PHOTO, CANDIDATS))
                .isInstanceOf(RequeteInvalideException.class)
                .hasMessageContaining("illisible");
    }

    @Test
    void unTexteRefuseDonneUnResultatVide() {
        serveur.expect(requestTo(URL + "/sentiment")).andRespond(withBadRequest());

        assertThat(client.analyserSentiment("Belle visite")).isEmpty();
    }

    @Test
    void unServiceArreteDonneUnResultatVide() {
        ServiceIaClient arrete = new ServiceIaClient("http://localhost:1");

        assertThat(arrete.reconnaitre(PHOTO, CANDIDATS)).isEmpty();
        assertThat(arrete.analyserSentiment("Belle visite")).isEmpty();
    }
}
