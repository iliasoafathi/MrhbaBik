package ma.pfa.tourisme.admin.dto;

import ma.pfa.tourisme.exploration.entity.Monument;

public record MonumentAdminDto(Long id, String nom, String adresse, double latitude, double longitude,
                               String horaires, Long villeId, String ville, String histoire, String epoque,
                               String styleArchitectural, String codeApiVision, String nomAnglais) {

    public static MonumentAdminDto depuis(Monument m) {
        return new MonumentAdminDto(m.getId(), m.getNom(), m.getAdresse(), m.getLatitude(), m.getLongitude(),
                m.getHoraires(), m.getVille().getId(), m.getVille().getNom(), m.getHistoire(), m.getEpoque(),
                m.getStyleArchitectural(), m.getCodeApiVision(), m.getNomAnglais());
    }
}
