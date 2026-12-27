package ma.pfa.tourisme.admin.dto;

import ma.pfa.tourisme.exploration.entity.Plat;

public record PlatAdminDto(Long id, String nom, String description, String imageUrl, Long villeId, String ville) {

    public static PlatAdminDto depuis(Plat p) {
        return new PlatAdminDto(p.getId(), p.getNom(), p.getDescription(), p.getImageUrl(),
                p.getVille().getId(), p.getVille().getNom());
    }
}
