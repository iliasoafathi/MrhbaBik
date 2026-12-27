import { DatePipe, PercentPipe } from '@angular/common';
import { Component, DestroyRef, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { Subscription } from 'rxjs';
import { messageErreur } from '../../../core/auth/auth.service';
import { BadgeSentiment, SENTIMENTS } from '../../../shared/badge-sentiment/badge-sentiment';
import { Sentiment } from '../../avis/avis.models';
import { Etoiles } from '../../avis/etoiles/etoiles';
import { lienLieu } from '../../exploration/exploration.models';
import { AvisAdminDto } from '../admin.models';
import { AdminService } from '../admin.service';
import { PaginationAdmin } from '../pagination/pagination';

/** Consultation de l'ensemble des avis (EF-32), sans modification ni suppression. */
@Component({
  selector: 'app-avis-admin',
  imports: [DatePipe, PercentPipe, RouterLink, MatButtonModule, MatIconModule, BadgeSentiment, Etoiles, PaginationAdmin],
  templateUrl: './avis.html',
  styleUrl: './avis.scss',
})
export class AvisAdmin {
  private readonly admin = inject(AdminService);
  private abonnement?: Subscription;

  protected readonly lienLieu = lienLieu;
  protected readonly filtres: { code: Sentiment | null; libelle: string; icone: string }[] = [
    { code: null, libelle: 'Tous', icone: 'apps' },
    ...(Object.keys(SENTIMENTS) as Sentiment[]).map((code) => ({ code, ...SENTIMENTS[code] })),
  ];
  protected readonly filtre = signal<Sentiment | null>(null);
  protected readonly avis = signal<AvisAdminDto[]>([]);
  protected readonly page = signal(0);
  protected readonly totalPages = signal(0);
  protected readonly total = signal(0);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);

  constructor() {
    inject(DestroyRef).onDestroy(() => this.abonnement?.unsubscribe());
    this.charger(0);
  }

  protected choisirFiltre(filtre: Sentiment | null): void {
    this.filtre.set(filtre);
    this.avis.set([]);
    this.charger(0);
  }

  protected charger(page = this.page()): void {
    this.abonnement?.unsubscribe();
    this.chargement.set(true);
    this.erreur.set(null);
    this.abonnement = this.admin.avis(this.filtre(), page).subscribe({
      next: (r) => {
        this.avis.set(r.content);
        this.page.set(r.page.number);
        this.totalPages.set(r.page.totalPages);
        this.total.set(r.page.totalElements);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger les avis.'));
        this.chargement.set(false);
      },
    });
  }
}
