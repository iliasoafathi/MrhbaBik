package ma.pfa.tourisme.exploration.dto;

import ma.pfa.tourisme.exploration.entity.Ville;

/** Ville, avec les coordonnées de son centre (carte, repli quand la position GPS est inconnue). */
public record VilleDto(Long id, String nom, String region, double latitude, double longitude) {

    public static VilleDto de(Ville v) {
        return new VilleDto(v.getId(), v.getNom(), v.getRegion(), v.getLatitude(), v.getLongitude());
    }
}
