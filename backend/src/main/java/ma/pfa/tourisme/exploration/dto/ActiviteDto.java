package ma.pfa.tourisme.exploration.dto;

import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.exploration.entity.TypeActivite;

/** Détail d'une activité (EF-22, EF-23) : la réservation est une redirection vers {@code lienReservation}. */
public record ActiviteDto(Long id, String titre, TypeActivite type, String description, double prix, Devise devise,
                          Long villeId, String ville, String partenaire, String lienReservation) {
}
