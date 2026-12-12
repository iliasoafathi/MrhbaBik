package ma.pfa.tourisme.commun.externe;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.queryParam;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.hamcrest.Matchers.startsWith;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class OpenMeteoClientTest {

    private MockRestServiceServer serveur;
    private OpenMeteoClient client;

    @BeforeEach
    void initialiser() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://api.open-meteo.com");
        serveur = MockRestServiceServer.bindTo(builder).build();
        client = new OpenMeteoClient(builder.build());
    }

    @Test
    void meteoActuelleLitLaReponseOpenMeteo() {
        serveur.expect(requestTo(startsWith("https://api.open-meteo.com/v1/forecast")))
                .andExpect(queryParam("latitude", "31.63"))
                .andExpect(queryParam("longitude", "-7.98"))
                .andRespond(withSuccess("""
                        {"current":{"time":"2026-12-12T10:00","interval":900,"temperature_2m":21.4,
                         "weather_code":2,"wind_speed_10m":12.5,"is_day":1}}
                        """, MediaType.APPLICATION_JSON));

        Optional<MeteoActuelle> meteo = client.meteoActuelle(31.63, -7.98);

        assertThat(meteo).contains(new MeteoActuelle(21.4, 2, 12.5, true));
        serveur.verify();
    }

    @Test
    void meteoActuelleRenvoieVideSiOpenMeteoEchoue() {
        serveur.expect(requestTo(startsWith("https://api.open-meteo.com/v1/forecast")))
                .andRespond(withServerError());

        assertThat(client.meteoActuelle(31.63, -7.98)).isEmpty();
    }

    @Test
    void meteoActuelleRenvoieVideSiReponseIncomplete() {
        serveur.expect(requestTo(startsWith("https://api.open-meteo.com/v1/forecast")))
                .andRespond(withSuccess("{\"current\":{\"is_day\":1}}", MediaType.APPLICATION_JSON));

        assertThat(client.meteoActuelle(31.63, -7.98)).isEmpty();
    }
}
