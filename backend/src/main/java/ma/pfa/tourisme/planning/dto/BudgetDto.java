package ma.pfa.tourisme.planning.dto;

import java.util.List;
import ma.pfa.tourisme.commun.entity.Devise;

/** Budget du voyage (EF-16), dans la devise choisie. */
public record BudgetDto(Devise devise, double budgetGlobal, double budgetJournalier, List<PosteBudgetDto> repartition) {
}
