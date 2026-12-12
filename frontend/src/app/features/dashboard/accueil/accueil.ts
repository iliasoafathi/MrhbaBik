import { DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService, messageErreur } from '../../../core/auth/auth.service';
import { EtatPosition, PositionService } from '../../../core/position/position.service';
import { Actualites } from '../actualites/actualites';
import { TableauDeBordDto } from '../dashboard.models';
import { DashboardService } from '../dashboard.service';
import { salutation } from '../salutation';
import { ServicesVoyageurs } from '../services-voyageurs/services-voyageurs';
import { Suggestions } from '../suggestions/suggestions';
import { Urgences } from '../urgences/urgences';

/** Au-delà de cette distance, on n'écrit pas « près de » la ville. */
const DISTANCE_PROCHE_KM = 30;

/** Accueil contextualisé (EF-06 à EF-11). */
@Component({
  selector: 'app-accueil',
  imports: [DecimalPipe, MatButtonModule, MatIconModule, Suggestions, ServicesVoyageurs, Urgences, Actualites],
  templateUrl: './accueil.html',
  styleUrl: './accueil.scss',
})
export class Accueil implements OnInit {
  private readonly dashboard = inject(DashboardService);
  private readonly positionService = inject(PositionService);
  private readonly auth = inject(AuthService);

  protected readonly salutation = computed(() => salutation(new Date(), this.auth.utilisateur()?.prenom));
  protected readonly etatPosition = signal<EtatPosition | 'recherche'>('recherche');
  protected readonly tableau = signal<TableauDeBordDto | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  protected readonly distanceProche = DISTANCE_PROCHE_KM;

  /** Numéros locaux seulement si la ville vient de la position réelle. */
  protected readonly villeUrgences = computed(() => {
    const t = this.tableau();
    return t && !t.positionParDefaut ? t.ville.id : null;
  });

  private position?: { latitude: number; longitude: number };

  async ngOnInit(): Promise<void> {
    const resultat = await this.positionService.obtenir();
    this.etatPosition.set(resultat.etat);
    if (resultat.etat === 'ok' && resultat.latitude !== undefined && resultat.longitude !== undefined) {
      this.position = { latitude: resultat.latitude, longitude: resultat.longitude };
    }
    this.charger();
  }

  protected charger(): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.dashboard.tableauDeBord(this.position).subscribe({
      next: (t) => {
        this.tableau.set(t);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger la météo et les suggestions.'));
        this.chargement.set(false);
      },
    });
  }
}
