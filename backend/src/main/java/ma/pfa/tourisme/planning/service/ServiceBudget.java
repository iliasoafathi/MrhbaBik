package ma.pfa.tourisme.planning.service;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import ma.pfa.tourisme.planning.dto.BudgetDto;
import ma.pfa.tourisme.planning.dto.PosteBudgetDto;
import ma.pfa.tourisme.planning.entity.ActiviteProgrammee;
import ma.pfa.tourisme.planning.entity.PosteDepense;
import ma.pfa.tourisme.planning.entity.Voyage;
import org.springframework.stereotype.Service;

/**
 * Budget du voyage (EF-16) : budget journalier, répartition 40/30/30 et coût estimé de chaque activité,
 * tiré du budget saisi (aucun tarif inventé) : la part restauration est répartie entre les repas, la part
 * transports et visites entre les visites d'un lieu. Les demi-journées libres coûtent 0.
 */
@Service
public class ServiceBudget {

    /** Répartit les coûts entre les activités (génération), puis résume le budget. */
    public BudgetDto calculer(Voyage voyage) {
        Map<PosteDepense, Double> repartition = voyage.calculerRepartition();
        List<ActiviteProgrammee> activites = voyage.getJours().stream().flatMap(j -> j.getActivites().stream()).toList();

        long repas = activites.stream().filter(ServiceBudget::estRepas).count();
        long visites = activites.stream().filter(a -> !estRepas(a) && a.getLieu() != null).count();
        double coutRepas = repas == 0 ? 0 : repartition.get(PosteDepense.RESTAURATION) / repas;
        double coutVisite = visites == 0 ? 0 : repartition.get(PosteDepense.TRANSPORT_VISITES) / visites;
        activites.forEach(a -> a.setCoutEstime(arrondir(
                estRepas(a) ? coutRepas : a.getLieu() != null ? coutVisite : 0)));

        return resumer(voyage);
    }

    /** Budget d'un voyage dont les coûts sont déjà répartis (voyage sauvegardé) : ne modifie rien. */
    public BudgetDto resumer(Voyage voyage) {
        Map<PosteDepense, Double> repartition = voyage.calculerRepartition();
        List<PosteBudgetDto> postes = Arrays.stream(PosteDepense.values())
                .map(p -> new PosteBudgetDto(p, p.getPart(), arrondir(repartition.get(p))))
                .toList();
        return new BudgetDto(voyage.getDevise(), arrondir(voyage.getBudgetGlobal()),
                arrondir(voyage.getBudgetJournalier()), postes);
    }

    private static boolean estRepas(ActiviteProgrammee a) {
        return Creneau.depuisLibelle(a.getCreneau()).map(Creneau::repas).orElse(false);
    }

    static double arrondir(double montant) {
        return Math.round(montant * 100) / 100.0;
    }
}
