package ma.pfa.tourisme.admin.dto;

import ma.pfa.tourisme.exploration.entity.CategorieLieu;
import ma.pfa.tourisme.exploration.entity.Lieu;

public record LieuAdminDto(Long id, String nom, CategorieLieu categorie, String adresse, double latitude,
                           double longitude, String horaires, Long villeId, String ville) {

    public static LieuAdminDto depuis(Lieu l) {
        return new LieuAdminDto(l.getId(), l.getNom(), l.getCategorie(), l.getAdresse(), l.getLatitude(),
                l.getLongitude(), l.getHoraires(), l.getVille().getId(), l.getVille().getNom());
    }
}
