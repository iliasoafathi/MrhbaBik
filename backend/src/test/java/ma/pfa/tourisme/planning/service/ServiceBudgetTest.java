package ma.pfa.tourisme.planning.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import ma.pfa.tourisme.commun.entity.Devise;
import ma.pfa.tourisme.exploration.entity.Lieu;
import ma.pfa.tourisme.planning.dto.BudgetDto;
import ma.pfa.tourisme.planning.dto.PosteBudgetDto;
import ma.pfa.tourisme.planning.entity.ActiviteProgrammee;
import ma.pfa.tourisme.planning.entity.JourItineraire;
import ma.pfa.tourisme.planning.entity.PosteDepense;
import ma.pfa.tourisme.planning.entity.Voyage;
import org.junit.jupiter.api.Test;

class ServiceBudgetTest {

    private final ServiceBudget serviceBudget = new ServiceBudget();

    private static ActiviteProgrammee activite(Creneau creneau, boolean avecLieu) {
        ActiviteProgrammee a = new ActiviteProgrammee();
        a.setCreneau(creneau.libelle());
        if (avecLieu) {
            Lieu l = new Lieu();
            l.setId((long) creneau.ordinal());
            a.setLieu(l);
        }
        return a;
    }

    /** 2 jours ; 4 repas, 3 visites avec lieu, 1 demi-journée libre. */
    private static Voyage voyage() {
        Voyage v = new Voyage();
        v.setDevise(Devise.EUR);
        v.setDureeJours(2);
        v.setBudgetGlobal(1000);
        for (int i = 0; i < 2; i++) {
            JourItineraire j = new JourItineraire();
            j.ajouterActivite(activite(Creneau.MATIN, true));
            j.ajouterActivite(activite(Creneau.DEJEUNER, i == 0));
            j.ajouterActivite(activite(Creneau.APRES_MIDI, i == 0));
            j.ajouterActivite(activite(Creneau.SOIR, false));
            v.ajouterJour(j);
        }
        return v;
    }

    @Test
    void calculeLeBudgetJournalierEtLaRepartition403030() {
        BudgetDto budget = serviceBudget.calculer(voyage());

        assertThat(budget.devise()).isEqualTo(Devise.EUR);
        assertThat(budget.budgetJournalier()).isEqualTo(500);
        assertThat(budget.repartition()).extracting(PosteBudgetDto::poste)
                .containsExactly(PosteDepense.HEBERGEMENT, PosteDepense.RESTAURATION, PosteDepense.TRANSPORT_VISITES);
        assertThat(budget.repartition()).extracting(PosteBudgetDto::montant).containsExactly(400.0, 300.0, 300.0);
    }

    @Test
    void repartitLesPartsEntreRepasEtVisitesEtLaisseLesDemiJourneesLibresAZero() {
        Voyage v = voyage();
        serviceBudget.calculer(v);

        JourItineraire jour2 = v.getJours().get(1);
        assertThat(jour2.getActivites().get(0).getCoutEstime()).isEqualTo(100);   // visite : 300 / 3
        assertThat(jour2.getActivites().get(1).getCoutEstime()).isEqualTo(75);    // repas : 300 / 4
        assertThat(jour2.getActivites().get(2).getCoutEstime()).isZero();         // demi-journée libre
        double totalActivites = v.getJours().stream().mapToDouble(JourItineraire::calculerCoutJour).sum();
        assertThat(totalActivites).isCloseTo(600, within(0.01));                  // restauration + transports et visites
    }

    @Test
    void sansVisiteLaPartVisitesNEstPasRepartie() {
        Voyage v = new Voyage();
        v.setDureeJours(1);
        v.setBudgetGlobal(100);
        JourItineraire j = new JourItineraire();
        j.ajouterActivite(activite(Creneau.MATIN, false));
        v.ajouterJour(j);

        serviceBudget.calculer(v);

        assertThat(j.calculerCoutJour()).isZero();
    }
}
