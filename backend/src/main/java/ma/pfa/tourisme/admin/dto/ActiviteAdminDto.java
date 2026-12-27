package ma.pfa.tourisme.admin.dto;

import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.exploration.entity.Activite;
import ma.pfa.tourisme.exploration.entity.TypeActivite;

public record ActiviteAdminDto(Long id, String titre, TypeActivite type, String description, double prix,
                               Devise devise, String lienReservation, Long villeId, String ville,
                               Long partenaireId, String partenaire) {

    public static ActiviteAdminDto depuis(Activite a) {
        return new ActiviteAdminDto(a.getId(), a.getTitre(), a.getType(), a.getDescription(), a.getPrix(),
                a.getDevise(), a.getLienReservation(), a.getVille().getId(), a.getVille().getNom(),
                a.getPartenaire().getId(), a.getPartenaire().getNom());
    }
}
