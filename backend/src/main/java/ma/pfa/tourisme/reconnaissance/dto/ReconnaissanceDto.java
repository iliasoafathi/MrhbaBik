package ma.pfa.tourisme.reconnaissance.dto;

import java.util.List;
import ma.pfa.tourisme.exploration.dto.FicheMonumentDto;
import ma.pfa.tourisme.exploration.dto.MonumentProcheDto;

/**
 * Résultat d'une reconnaissance : {@code fiche} si le monument est reconnu, sinon {@code suggestions} à choisir
 * manuellement. {@code scoreConfiance} est null si l'IA n'a pas répondu.
 */
public record ReconnaissanceDto(StatutReconnaissance statut, Double scoreConfiance, FicheMonumentDto fiche,
                                List<MonumentProcheDto> suggestions) {
}
