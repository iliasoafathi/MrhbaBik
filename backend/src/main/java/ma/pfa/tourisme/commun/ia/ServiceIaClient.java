package ma.pfa.tourisme.commun.ia;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import ma.pfa.tourisme.avis.entity.Sentiment;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Client HTTP de service-ia (FastAPI) : timeout 2 s / 10 s, Optional vide en cas d'échec. */
@Component
@Profile("!mock")
public class ServiceIaClient implements ServiceIa {

    private static final Logger LOG = LoggerFactory.getLogger(ServiceIaClient.class);

    private final RestClient restClient;

    @Autowired
    public ServiceIaClient(@Value("${app.ia.url}") String urlBase) {
        SimpleClientHttpRequestFactory fabrique = new SimpleClientHttpRequestFactory();
        fabrique.setConnectTimeout(Duration.ofSeconds(2));
        fabrique.setReadTimeout(Duration.ofSeconds(10));
        this.restClient = RestClient.builder().baseUrl(urlBase).requestFactory(fabrique).build();
    }

    /** Pour les tests : client déjà configuré (ex. lié à MockRestServiceServer). */
    ServiceIaClient(RestClient restClient) {
        this.restClient = restClient;
    }

    @Override
    public Optional<ResultatReconnaissance> reconnaitre(byte[] image, List<CandidatMonument> candidats) {
        if (candidats.isEmpty()) {
            return Optional.of(new ResultatReconnaissance(null, 0));
        }
        HttpHeaders json = new HttpHeaders();
        json.setContentType(MediaType.APPLICATION_JSON);
        MultiValueMap<String, Object> corps = new LinkedMultiValueMap<>();
        corps.add("image", new PhotoEnvoyee(image));
        corps.add("candidats", new HttpEntity<>(candidats, json));
        try {
            ReponseReconnaissance r = restClient.post().uri("/recognize")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(corps)
                    .retrieve()
                    .body(ReponseReconnaissance.class);
            if (r == null || r.scoreConfiance() == null) {
                LOG.warn("service-ia : réponse de reconnaissance incomplète");
                return Optional.empty();
            }
            return Optional.of(new ResultatReconnaissance(r.codeMonument(), r.scoreConfiance()));
        } catch (HttpClientErrorException.BadRequest e) {
            // Fichier tronqué ou image démesurée : la photo est en cause, pas le service.
            LOG.warn("service-ia : photo refusée : {}", e.getMessage());
            throw new RequeteInvalideException("Photo illisible. Essayez avec une autre photo.");
        } catch (RestClientException e) {
            LOG.warn("service-ia : reconnaissance indisponible : {}", e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public Optional<ResultatSentiment> analyserSentiment(String texte) {
        try {
            ReponseSentiment r = restClient.post().uri("/sentiment")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("texte", texte))
                    .retrieve()
                    .body(ReponseSentiment.class);
            if (r == null || r.sentiment() == null || r.score() == null) {
                LOG.warn("service-ia : réponse de sentiment incomplète");
                return Optional.empty();
            }
            return Optional.of(new ResultatSentiment(r.sentiment(), r.score()));
        } catch (RestClientException e) {
            LOG.warn("service-ia : analyse de sentiment indisponible : {}", e.getMessage());
            return Optional.empty();
        }
    }

    /** Un nom de fichier est nécessaire pour que FastAPI traite la partie comme un fichier. */
    private static final class PhotoEnvoyee extends ByteArrayResource {

        PhotoEnvoyee(byte[] contenu) {
            super(contenu);
        }

        @Override
        public String getFilename() {
            return "photo";
        }
    }

    record ReponseReconnaissance(String codeMonument, Double scoreConfiance) {
    }

    record ReponseSentiment(Sentiment sentiment, Double score) {
    }
}
