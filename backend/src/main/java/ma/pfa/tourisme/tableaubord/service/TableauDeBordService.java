package ma.pfa.tourisme.tableaubord.service;

import java.util.Optional;
import lombok.RequiredArgsConstructor;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;
import ma.pfa.tourisme.commun.erreur.RessourceIntrouvableException;
import ma.pfa.tourisme.commun.externe.MeteoActuelle;
import ma.pfa.tourisme.commun.externe.OpenMeteoClient;
import ma.pfa.tourisme.exploration.entity.Ville;
import ma.pfa.tourisme.exploration.repository.VilleRepository;
import ma.pfa.tourisme.tableaubord.dto.MeteoDto;
import ma.pfa.tourisme.tableaubord.dto.TableauDeBordDto;
import ma.pfa.tourisme.tableaubord.dto.VilleDto;
import org.springframework.stereotype.Service;

/**
 * Accueil contextualisé (EF-06), météo locale (EF-07) et suggestions (EF-08).
 * Volontairement non transactionnel : l'appel à Open-Meteo (jusqu'à 7 s) ne doit pas garder
 * une connexion à la base ouverte.
 */
@Service
@RequiredArgsConstructor
public class TableauDeBordService {

    /** Ville utilisée quand le visiteur ne partage pas sa position. */
    static final String VILLE_PAR_DEFAUT = "Marrakech";
    private static final double RAYON_TERRE_KM = 6371;

    private final VilleRepository villeRepository;
    private final OpenMeteoClient openMeteoClient;
    private final SuggestionService suggestionService;

    public TableauDeBordDto consulter(Double latitude, Double longitude) {
        verifierPosition(latitude, longitude);
        boolean parDefaut = latitude == null;

        Ville ville = parDefaut
                ? villeRepository.findByNomIgnoreCase(VILLE_PAR_DEFAUT)
                        .or(() -> villeRepository.findAll().stream().findFirst())
                        .orElseThrow(() -> new RessourceIntrouvableException("Aucune ville en base."))
                : villeRepository.trouverLaPlusProche(latitude, longitude)
                        .orElseThrow(() -> new RessourceIntrouvableException("Aucune ville en base."));

        double lat = parDefaut ? ville.getLatitude() : latitude;
        double lon = parDefaut ? ville.getLongitude() : longitude;
        Optional<MeteoActuelle> meteo = openMeteoClient.meteoActuelle(arrondir(lat), arrondir(lon));
        SuggestionService.Regle regle = SuggestionService.choisirRegle(meteo);

        return new TableauDeBordDto(
                new VilleDto(ville.getId(), ville.getNom(), ville.getRegion()),
                parDefaut ? null : Math.round(distanceKm(lat, lon, ville.getLatitude(), ville.getLongitude()) * 10) / 10.0,
                parDefaut,
                meteo.map(TableauDeBordService::versDto).orElseGet(MeteoDto::indisponible),
                regle.raison(),
                suggestionService.suggerer(regle, ville.getId()));
    }

    private static void verifierPosition(Double latitude, Double longitude) {
        if ((latitude == null) != (longitude == null)) {
            throw new RequeteInvalideException("Latitude et longitude doivent être fournies ensemble.");
        }
        if (latitude != null && (latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180)) {
            throw new RequeteInvalideException("Coordonnées hors limites.");
        }
    }

    /** Arrondi à 0,01° (environ 1 km) : partage du cache météo et pas de position précise envoyée à l'API. */
    static double arrondir(double coordonnee) {
        return Math.round(coordonnee * 100) / 100.0;
    }

    /** Distance orthodromique (formule de haversine). */
    static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RAYON_TERRE_KM * Math.asin(Math.sqrt(a));
    }

    private static MeteoDto versDto(MeteoActuelle m) {
        ConditionMeteo condition = ConditionMeteo.depuisCode(m.codeMeteo());
        return new MeteoDto(true, m.temperature(), m.codeMeteo(), condition.libelle(), condition.icone(m.estJour()),
                m.vent(), m.estJour(), MeteoDto.SOURCE, MeteoDto.SOURCE_URL);
    }
}
