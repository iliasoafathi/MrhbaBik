package ma.pfa.tourisme.planning.dto;

import ma.pfa.tourisme.planning.entity.PosteDepense;

/** Un poste de la répartition 40/30/30 : part (0 à 1) et montant dans la devise du voyage. */
public record PosteBudgetDto(PosteDepense poste, double part, double montant) {
}
