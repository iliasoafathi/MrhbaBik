package ma.pfa.tourisme.admin.dto;

import ma.pfa.tourisme.exploration.entity.Partenaire;

/** Partenaire proposé dans le formulaire d'une activité. */
public record PartenaireDto(Long id, String nom, String siteWeb) {

    public static PartenaireDto depuis(Partenaire p) {
        return new PartenaireDto(p.getId(), p.getNom(), p.getSiteWeb());
    }
}
