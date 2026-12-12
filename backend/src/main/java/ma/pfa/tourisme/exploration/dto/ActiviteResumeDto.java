package ma.pfa.tourisme.exploration.dto;

import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.exploration.entity.TypeActivite;

/** Activité du catalogue (EF-22), version allégée pour la liste. Le prix est indicatif. */
public record ActiviteResumeDto(Long id, String titre, TypeActivite type, double prix, Devise devise,
                                String ville, String partenaire) {
}
