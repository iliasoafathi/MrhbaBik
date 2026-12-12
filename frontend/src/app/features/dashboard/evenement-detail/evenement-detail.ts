import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { messageErreur } from '../../../core/auth/auth.service';
import { EvenementDto } from '../dashboard.models';
import { DashboardService } from '../dashboard.service';

/** Détail d'un événement culturel (EF-11). */
@Component({
  selector: 'app-evenement-detail',
  imports: [DatePipe, RouterLink, MatButtonModule, MatIconModule],
  templateUrl: './evenement-detail.html',
  styleUrl: './evenement-detail.scss',
})
export class EvenementDetail implements OnInit {
  private readonly dashboard = inject(DashboardService);
  private readonly route = inject(ActivatedRoute);

  protected readonly evenement = signal<EvenementDto | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  protected readonly introuvable = signal(false);

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    this.chargement.set(true);
    this.erreur.set(null);
    this.introuvable.set(false);
    if (!Number.isInteger(id) || id <= 0) {
      this.introuvable.set(true);
      this.chargement.set(false);
      return;
    }
    this.dashboard.evenement(id).subscribe({
      next: (e) => {
        this.evenement.set(e);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.introuvable.set(e instanceof HttpErrorResponse && e.status === 404);
        this.erreur.set(messageErreur(e, "Impossible de charger l'événement."));
        this.chargement.set(false);
      },
    });
  }
}
