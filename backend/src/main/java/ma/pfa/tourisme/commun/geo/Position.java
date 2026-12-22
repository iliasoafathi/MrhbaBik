package ma.pfa.tourisme.commun.geo;

import java.util.Optional;
import ma.pfa.tourisme.commun.erreur.RequeteInvalideException;

/** Position GPS (WGS 84) valide. */
public record Position(double latitude, double longitude) {

    private static final double RAYON_TERRE_METRES = 6_371_000;

    public Position {
        // Écrit ainsi pour refuser aussi NaN.
        if (!(Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180)) {
            throw new RequeteInvalideException("Coordonnées GPS invalides.");
        }
    }

    /** Position facultative d'une requête : les deux coordonnées, ou aucune. */
    public static Optional<Position> de(Double latitude, Double longitude) {
        if ((latitude == null) != (longitude == null)) {
            throw new RequeteInvalideException("Latitude et longitude doivent être fournies ensemble.");
        }
        return latitude == null ? Optional.empty() : Optional.of(new Position(latitude, longitude));
    }

    /** Distance à vol d'oiseau en mètres (formule de haversine). */
    public double distanceMetres(double autreLatitude, double autreLongitude) {
        double dLat = Math.toRadians(autreLatitude - latitude);
        double dLon = Math.toRadians(autreLongitude - longitude);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(autreLatitude))
                * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * RAYON_TERRE_METRES * Math.asin(Math.sqrt(h));
    }
}
