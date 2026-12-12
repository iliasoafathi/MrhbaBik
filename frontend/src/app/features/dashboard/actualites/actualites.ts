import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { messageErreur } from '../../../core/auth/auth.service';
import { EvenementResumeDto } from '../dashboard.models';
import { DashboardService } from '../dashboard.service';

const TAILLE_PAGE = 6;

/** Actualités culturelles (EF-11) : événements en cours ou à venir. */
@Component({
  selector: 'app-actualites',
  imports: [DatePipe, RouterLink, MatButtonModule, MatIconModule],
  templateUrl: './actualites.html',
  styleUrl: './actualites.scss',
})
export class Actualites implements OnInit {
  private readonly dashboard = inject(DashboardService);

  protected readonly evenements = signal<EvenementResumeDto[]>([]);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  private readonly page = signal(0);
  private readonly totalPages = signal(0);
  protected readonly encoreDesPages = computed(() => this.page() + 1 < this.totalPages());

  ngOnInit(): void {
    this.charger(0);
  }

  protected charger(page: number): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.dashboard.evenements(page, TAILLE_PAGE).subscribe({
      next: (p) => {
        this.evenements.update((liste) => (page === 0 ? p.content : [...liste, ...p.content]));
        this.page.set(p.page.number);
        this.totalPages.set(p.page.totalPages);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger les actualités culturelles.'));
        this.chargement.set(false);
      },
    });
  }

  protected suivante(): void {
    this.charger(this.page() + 1);
  }

  /** Après une erreur : recharge la page qui a échoué. */
  protected reessayer(): void {
    this.charger(this.evenements().length ? this.page() + 1 : 0);
  }
}
