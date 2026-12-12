package ma.pfa.tourisme.commun.externe;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Duration;
import java.util.Optional;
import ma.pfa.tourisme.commun.config.CacheConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Client Open-Meteo (gratuit, sans clé, usage non commercial, attribution CC BY 4.0).
 * Timeout 2 s / 5 s ; en cas d'échec, renvoie un Optional vide (jamais mis en cache).
 */
@Component
public class OpenMeteoClient {

    private static final Logger LOG = LoggerFactory.getLogger(OpenMeteoClient.class);

    private final RestClient restClient;

    @Autowired
    public OpenMeteoClient(@Value("${app.externe.open-meteo.url:https://api.open-meteo.com}") String urlBase) {
        SimpleClientHttpRequestFactory fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(Duration.ofSeconds(2));
        fabrique.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().baseUrl(urlBase).requestFactory(fabrique).build();
    }

    /** Pour les tests : client déjà configuré (ex. lié à MockRestServiceServer). */
    OpenMeteoClient(RestClient restClient) {
        this.restClient = restClient;
    }

    /**
     * Météo actuelle aux coordonnées données. L'appelant arrondit les coordonnées à 0,01°
     * pour que le cache (30 min) soit partagé entre voisins.
     */
    @Cacheable(cacheNames = CacheConfig.CACHE_METEO, key = "#latitude + ',' + #longitude", unless = "#result == null")
    public Optional<MeteoActuelle> meteoActuelle(double latitude, double longitude) {
        try {
            ReponseOpenMeteo reponse = restClient.get()
                    .uri(u -> u.path("/v1/forecast")
                            .queryParam("latitude", latitude)
                            .queryParam("longitude", longitude)
                            .queryParam("current", "temperature_2m,weather_code,wind_speed_10m,is_day")
                            .queryParam("wind_speed_unit", "kmh")
                            .build())
                    .retrieve()
                    .body(ReponseOpenMeteo.class);
            if (reponse == null || reponse.current() == null || reponse.current().temperature() == null
                    || reponse.current().codeMeteo() == null) {
                LOG.warn("Open-Meteo : réponse incomplète");
                return Optional.empty();
            }
            Courant c = reponse.current();
            return Optional.of(new MeteoActuelle(c.temperature(), c.codeMeteo(),
                    c.vent() == null ? 0 : c.vent(), c.estJour() == null || c.estJour() == 1));
        } catch (RestClientException e) {
            LOG.warn("Open-Meteo indisponible : {}", e.getMessage());
            return Optional.empty();
        }
    }

    record ReponseOpenMeteo(Courant current) {
    }

    record Courant(
            @JsonProperty("temperature_2m") Double temperature,
            @JsonProperty("weather_code") Integer codeMeteo,
            @JsonProperty("wind_speed_10m") Double vent,
            @JsonProperty("is_day") Integer estJour) {
    }
}
