package ma.pfa.tourisme.admin.dto;

import ma.pfa.tourisme.exploration.entity.NumeroUrgence;
import ma.pfa.tourisme.exploration.entity.Ville;

public record NumeroUrgenceAdminDto(Long id, String service, String numero, Long villeId, String ville) {

    public static NumeroUrgenceAdminDto depuis(NumeroUrgence n) {
        Ville v = n.getVille();
        return new NumeroUrgenceAdminDto(n.getId(), n.getService(), n.getNumero(),
                v == null ? null : v.getId(), v == null ? null : v.getNom());
    }
}
