import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { RouterLink } from '@angular/router';
import { messageErreur } from '../../../core/auth/auth.service';
import { resumeDuree } from '../planifier/planifier';
import { OngletsPlanning } from '../onglets/onglets';
import { VoyageResumeDto } from '../planning.models';
import { PlanningService } from '../planning.service';

/** Liste des voyages sauvegardés du voyageur connecté, du plus récent au plus ancien (EF-19). */
@Component({
  selector: 'app-mes-voyages',
  imports: [DatePipe, DecimalPipe, RouterLink, MatButtonModule, MatIconModule, OngletsPlanning],
  templateUrl: './mes-voyages.html',
  styleUrl: './mes-voyages.scss',
})
export class MesVoyages implements OnInit {
  private readonly planning = inject(PlanningService);

  protected readonly voyages = signal<VoyageResumeDto[]>([]);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);
  private readonly page = signal(0);
  private readonly totalPages = signal(0);
  protected readonly encorePlus = computed(() => this.page() + 1 < this.totalPages());
  protected readonly resumeDuree = resumeDuree;

  ngOnInit(): void {
    this.charger(0);
  }

  protected charger(page: number): void {
    this.chargement.set(true);
    this.erreur.set(null);
    this.planning.mesVoyages(page).subscribe({
      next: (p) => {
        this.voyages.update((v) => (page === 0 ? p.content : [...v, ...p.content]));
        this.page.set(p.page.number);
        this.totalPages.set(p.page.totalPages);
        this.chargement.set(false);
      },
      error: (e: unknown) => {
        this.erreur.set(messageErreur(e, 'Impossible de charger vos voyages.'));
        this.chargement.set(false);
      },
    });
  }

  protected suivante(): void {
    this.charger(this.page() + 1);
  }
}
