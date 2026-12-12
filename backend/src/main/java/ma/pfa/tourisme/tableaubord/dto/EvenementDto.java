package ma.pfa.tourisme.tableaubord.dto;

import ma.pfa.tourisme.exploration.dto.VilleDto;
import java.time.LocalDate;

/** Détail d'un événement culturel (EF-11). {@code ville} null : événement sans ville précise. */
public record EvenementDto(Long id, String titre, String description, LocalDate dateDebut, LocalDate dateFin,
                           VilleDto ville) {
}
