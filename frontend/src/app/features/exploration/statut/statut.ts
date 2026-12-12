import { Component, computed, input } from '@angular/core';
import { MatIconModule } from '@angular/material/icon';
import { StatutOuverture } from '../exploration.models';

const STATUTS: Record<StatutOuverture, { libelle: string; icone: string }> = {
  OUVERT: { libelle: 'Ouvert', icone: 'schedule' },
  FERME: { libelle: 'Fermé', icone: 'block' },
  INCONNU: { libelle: 'Horaires inconnus', icone: 'help' },
  ACCES_RESERVE: { libelle: 'Accès réservé aux musulmans · visite extérieure', icone: 'visibility' },
};

/** Badge du statut d'ouverture : toujours une icône et un mot, jamais la couleur seule. */
@Component({
  selector: 'app-statut-ouverture',
  imports: [MatIconModule],
  template: `<span class="statut" [class]="'statut statut-' + statut().toLowerCase()"
    ><mat-icon aria-hidden="true">{{ infos().icone }}</mat-icon>{{ infos().libelle }}</span
  >`,
  styles: `
    .statut {
      display: inline-flex;
      align-items: center;
      gap: 4px;
      padding: 4px var(--espace-1);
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
    .statut-ouvert {
      background: var(--etat-positif-fond);
      color: var(--etat-positif-texte);
    }
    .statut-ferme {
      background: var(--etat-negatif-fond);
      color: var(--etat-negatif-texte);
    }
    .statut-inconnu {
      background: var(--etat-neutre-fond);
      color: var(--etat-neutre-texte);
    }
    .statut-acces_reserve {
      background: var(--c-creme);
      color: var(--texte);
    }
  `,
})
export class StatutOuvertureBadge {
  readonly statut = input.required<StatutOuverture>();
  protected readonly infos = computed(() => STATUTS[this.statut()]);
}
