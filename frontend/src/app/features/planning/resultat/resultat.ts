import { DecimalPipe } from '@angular/common';
import { Component, computed, input, output } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { COMPAGNONS, POSTES, STANDINGS, THEMATIQUES, VoyageGenereDto } from '../planning.models';

const ICONES_CRENEAU: Record<string, string> = {
  Matin: 'wb_sunny',
  'Déjeuner': 'restaurant',
  'Après-midi': 'wb_twilight',
  Soir: 'dark_mode',
};

/** Programme généré : budget (EF-16), jours (EF-15) et plats de la région (EF-17). */
@Component({
  selector: 'app-resultat',
  imports: [DecimalPipe, MatButtonModule, MatIconModule],
  templateUrl: './resultat.html',
  styleUrl: './resultat.scss',
})
export class Resultat {
  readonly voyage = input.required<VoyageGenereDto>();
  readonly modifier = output<void>();

  protected readonly postes = POSTES;

  protected readonly resume = computed(() => {
    const v = this.voyage();
    return [
      COMPAGNONS.find((c) => c.valeur === v.compagnons)?.libelle,
      STANDINGS.find((s) => s.valeur === v.standing)?.libelle,
      ...v.thematiques.map((t) => THEMATIQUES.find((x) => x.valeur === t)?.libelle),
    ]
      .filter(Boolean)
      .join(' · ');
  });

  protected icone(creneau: string): string {
    return ICONES_CRENEAU[creneau] ?? 'schedule';
  }
}
