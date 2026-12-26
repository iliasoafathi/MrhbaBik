import { Component, computed, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { Sentiment } from '../../features/avis/avis.models';

export const SENTIMENTS: Record<Sentiment, { libelle: string; icone: string }> = {
  POSITIF: { libelle: 'Positif', icone: 'sentiment_satisfied' },
  NEUTRE: { libelle: 'Neutre', icone: 'sentiment_neutral' },
  NEGATIF: { libelle: 'Négatif', icone: 'sentiment_dissatisfied' },
};
const NON_ANALYSE = { libelle: 'Non analysé', icone: 'hourglass_empty' };

/** Badge de sentiment d'un avis (EF-28) : toujours une icône et un mot, jamais la couleur seule. */
@Component({
  selector: 'app-badge-sentiment',
  imports: [MatIconModule],
  template: `<span [class]="'badge ' + (sentiment()?.toLowerCase() ?? 'non-analyse')"
    ><mat-icon aria-hidden="true">{{ infos().icone }}</mat-icon>{{ infos().libelle }}</span
  >`,
  styles: `
    .badge {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      padding: 4px var(--espace-1);
      border: 1px solid transparent;
      border-radius: var(--rayon-pilule);
      font-size: 12px;
      line-height: 16px;
      font-weight: 600;

      .mat-icon {
        width: 16px;
        height: 16px;
        font-size: 16px;
        flex-shrink: 0;
      }
    }
    .positif {
      background: var(--etat-positif-fond);
      color: var(--etat-positif-texte);
    }
    .neutre {
      background: var(--etat-neutre-fond);
      color: var(--etat-neutre-texte);
    }
    .negatif {
      background: var(--etat-negatif-fond);
      color: var(--etat-negatif-texte);
    }
    .non-analyse {
      border-color: var(--bordure);
      color: var(--texte-doux);
    }
  `,
})
export class BadgeSentiment {
  readonly sentiment = input.required<Sentiment | null>();
  protected readonly infos = computed(() => {
    const s = this.sentiment();
    return s ? SENTIMENTS[s] : NON_ANALYSE;
  });
}
