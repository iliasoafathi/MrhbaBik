package ma.pfa.tourisme.tableaubord.dto;

import java.time.LocalDate;

/** Événement culturel dans la liste des actualités (EF-11). */
public record EvenementResumeDto(Long id, String titre, LocalDate dateDebut, LocalDate dateFin, String ville) {
}
