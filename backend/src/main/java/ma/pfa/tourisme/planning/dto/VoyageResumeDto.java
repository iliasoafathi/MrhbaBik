package ma.pfa.tourisme.planning.dto;

import java.time.LocalDateTime;
import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.exploration.dto.VilleDto;

/** Ligne de la liste « Mes voyages » (EF-19). */
public record VoyageResumeDto(Long id, String titre, int dureeJours, VilleDto destinationPrincipale,
                              double budgetGlobal, Devise devise, LocalDateTime dateCreation, boolean estPartage) {
}
