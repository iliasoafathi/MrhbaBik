import { Component, effect, inject, input, signal, untracked } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { messageErreur } from '../../../core/auth/auth.service';
import { NumeroUrgenceDto } from '../dashboard.models';
import { DashboardService } from '../dashboard.service';

/** Numéros d'urgence (EF-10) : appel en un clic via un lien tel:. */
@Component({
  selector: 'app-urgences',
  imports: [MatButtonModule, MatIconModule],
  templateUrl: './urgences.html',
  styleUrl: './urgences.scss',
})
export class Urgences {
  private readonly dashboard = inject(DashboardService);

  /** Ville de l'utilisateur : ajoute ses numéros locaux. Null : numéros nationaux. */
  readonly villeId = input<number | null>(null);

  protected readonly numeros = signal<NumeroUrgenceDto[]>([]);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);

  constructor() {
    effect(() => {
      const ville = this.villeId();
      untracked(() => this.charger(ville));
    });
  }

  protected charger(villeId: number | null = this.villeId()): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.dashboard.numerosUrgence(villeId ?? undefined).subscribe({
      next: (n) => {
        this.numeros.set(n);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, "Impossible de charger les numéros d'urgence."));
        this.chargement.set(false);
      },
    });
  }
}
