import { Component, OnInit, inject, input, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { messageErreur } from '../../../core/auth/auth.service';
import { FavorisStore } from '../../exploration/favoris.store';
import { StatutOuvertureBadge } from '../../exploration/statut/statut';
import { FicheMonumentDto } from '../reconnaissance.models';

/** Fiche culturelle d'un monument (EF-27) : histoire, époque, style, accès et favori. */
@Component({
  selector: 'app-fiche-monument',
  imports: [MatButtonModule, MatIconModule, StatutOuvertureBadge],
  templateUrl: './fiche.html',
  styleUrl: './fiche.scss',
})
export class FicheMonument implements OnInit {
  readonly fiche = input.required<FicheMonumentDto>();

  protected readonly favoris = inject(FavorisStore);
  protected readonly erreur = signal<string | null>(null);

  ngOnInit(): void {
    this.favoris.chargerSiBesoin();
  }

  protected basculerFavori(): void {
    this.erreur.set(null);
    this.favoris.basculer(this.fiche().id)?.subscribe({
      error: (e: unknown) =>
        this.erreur.set(messageErreur(e, 'Impossible de mettre à jour vos favoris.')),
    });
  }
}
