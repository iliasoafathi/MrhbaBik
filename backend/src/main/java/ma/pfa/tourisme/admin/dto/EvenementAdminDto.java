package ma.pfa.tourisme.admin.dto;

import java.time.LocalDate;
import ma.pfa.tourisme.exploration.entity.EvenementCulturel;
import ma.pfa.tourisme.exploration.entity.Ville;

public record EvenementAdminDto(Long id, String titre, String description, LocalDate dateDebut, LocalDate dateFin,
                                Long villeId, String ville) {

    public static EvenementAdminDto depuis(EvenementCulturel e) {
        Ville v = e.getVille();
        return new EvenementAdminDto(e.getId(), e.getTitre(), e.getDescription(), e.getDateDebut(), e.getDateFin(),
                v == null ? null : v.getId(), v == null ? null : v.getNom());
    }
}
