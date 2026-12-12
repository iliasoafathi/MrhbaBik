import { DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { messageErreur } from '../../../core/auth/auth.service';
import { ActiviteDto, iconeTypeActivite, libelleTypeActivite } from '../exploration.models';
import { ExplorationService } from '../exploration.service';

/**
 * Détail d'une activité (EF-22) et réservation (EF-23) : simple redirection vers le site du partenaire,
 * aucun paiement dans l'application.
 */
@Component({
  selector: 'app-activite-detail',
  imports: [DecimalPipe, RouterLink, MatButtonModule, MatIconModule],
  templateUrl: './activite-detail.html',
  styleUrl: './activite-detail.scss',
})
export class ActiviteDetail implements OnInit {
  private readonly api = inject(ExplorationService);

  private readonly id = Number(inject(ActivatedRoute).snapshot.paramMap.get('id'));

  protected readonly activite = signal<ActiviteDto | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  protected readonly libelleType = libelleTypeActivite;
  protected readonly iconeType = iconeTypeActivite;

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.api.activite(this.id).subscribe({
      next: (a) => {
        this.activite.set(a);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, "Impossible de charger l'activité."));
        this.chargement.set(false);
      },
    });
  }
}
