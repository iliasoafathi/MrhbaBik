import { PercentPipe } from '@angular/common';
import { Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { MatButtonModule } from '@angular/material/button';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatIconModule } from '@angular/material/icon';
import { MatInputModule } from '@angular/material/input';
import { MatSelectModule } from '@angular/material/select';
import { ArcElement, ChartConfiguration, DoughnutController, Legend, Tooltip } from 'chart.js';
import { BaseChartDirective, provideCharts } from 'ng2-charts';
import { Subscription } from 'rxjs';
import { messageErreur } from '../../../core/auth/auth.service';
import { BadgeSentiment, SENTIMENTS } from '../../../shared/badge-sentiment/badge-sentiment';
import { Sentiment } from '../../avis/avis.models';
import { LieuAvecAvisDto, StatistiquesAvisDto } from '../admin.models';
import { AdminService } from '../admin.service';

const ORDRE: Sentiment[] = ['POSITIF', 'NEUTRE', 'NEGATIF'];
const JETONS: Record<Sentiment, string> = {
  POSITIF: '--c-sarcelle',
  NEUTRE: '--etat-neutre-texte',
  NEGATIF: '--etat-negatif-texte',
};

function couleur(jeton: string): string {
  return getComputedStyle(document.documentElement).getPropertyValue(jeton).trim();
}

/** Statistiques des sentiments filtrées par lieu et période (EF-33). */
@Component({
  selector: 'app-statistiques-admin',
  imports: [
    PercentPipe,
    MatButtonModule,
    MatFormFieldModule,
    MatIconModule,
    MatInputModule,
    MatSelectModule,
    BaseChartDirective,
    BadgeSentiment,
  ],
  providers: [provideCharts({ registerables: [DoughnutController, ArcElement, Tooltip, Legend] })],
  templateUrl: './statistiques.html',
  styleUrl: './statistiques.scss',
})
export class StatistiquesAdmin {
  private readonly admin = inject(AdminService);
  private abonnement?: Subscription;

  protected readonly lieux = signal<LieuAvecAvisDto[]>([]);
  protected readonly erreurLieux = signal<string | null>(null);
  protected readonly lieuId = signal<number | null>(null);
  protected readonly debut = signal('');
  protected readonly fin = signal('');
  protected readonly stats = signal<StatistiquesAvisDto | null>(null);
  protected readonly chargement = signal(true);
  protected readonly erreur = signal<string | null>(null);

  protected readonly periodeInvalide = computed(() => !!this.debut() && !!this.fin() && this.fin() < this.debut());
  protected readonly filtre = computed(() => this.lieuId() !== null || !!this.debut() || !!this.fin());
  protected readonly lignes = computed(() => {
    const s = this.stats();
    if (!s) {
      return [];
    }
    const part = (n: number) => (s.total ? n / s.total : 0);
    const lignes: { sentiment: Sentiment | null; nombre: number; part: number }[] = ORDRE.map((sentiment) => ({
      sentiment,
      nombre: s.sentiments[sentiment] ?? 0,
      part: part(s.sentiments[sentiment] ?? 0),
    }));
    if (s.nonAnalyses > 0) {
      lignes.push({ sentiment: null, nombre: s.nonAnalyses, part: part(s.nonAnalyses) });
    }
    return lignes;
  });

  protected readonly graphique = computed<ChartConfiguration<'doughnut'>['data']>(() => {
    const lignes = this.lignes();
    return {
      labels: lignes.map((l) => (l.sentiment ? SENTIMENTS[l.sentiment].libelle : 'Non analysé')),
      datasets: [
        {
          data: lignes.map((l) => l.nombre),
          backgroundColor: lignes.map((l) => couleur(l.sentiment ? JETONS[l.sentiment] : '--bordure')),
          borderColor: couleur('--c-blanc'),
          borderWidth: 2,
        },
      ],
    };
  });

  protected readonly options: ChartConfiguration<'doughnut'>['options'] = {
    responsive: true,
    maintainAspectRatio: false,
    cutout: '60%',
    animation: window.matchMedia?.('(prefers-reduced-motion: reduce)').matches ? false : { duration: 200 },
    plugins: {
      legend: {
        position: 'bottom',
        labels: { color: couleur('--texte'), font: { family: 'Plus Jakarta Sans', size: 14 } },
      },
    },
  };

  constructor() {
    inject(DestroyRef).onDestroy(() => this.abonnement?.unsubscribe());
    this.chargerLieux();
    this.charger();
  }

  protected chargerLieux(): void {
    this.erreurLieux.set(null);
    this.admin.lieuxAvecAvis().subscribe({
      next: (lieux) => this.lieux.set(lieux),
      error: (e: unknown) => this.erreurLieux.set(messageErreur(e, 'Impossible de charger les lieux.')),
    });
  }

  protected changerLieu(id: number | null): void {
    this.lieuId.set(id);
    this.charger();
  }

  protected changerDebut(jour: string): void {
    this.debut.set(jour);
    this.charger();
  }

  protected changerFin(jour: string): void {
    this.fin.set(jour);
    this.charger();
  }

  protected reinitialiser(): void {
    this.lieuId.set(null);
    this.debut.set('');
    this.fin.set('');
    this.charger();
  }

  protected charger(): void {
    this.abonnement?.unsubscribe();
    this.erreur.set(null);
    if (this.periodeInvalide()) {
      this.stats.set(null);
      this.chargement.set(false);
      return;
    }
    this.chargement.set(true);
    this.abonnement = this.admin
      .statistiques({ lieuId: this.lieuId(), debut: this.debut(), fin: this.fin() })
      .subscribe({
        next: (s) => {
          this.stats.set(s);
          this.chargement.set(false);
        },
        error: (e: unknown) => {
          this.stats.set(null);
          this.erreur.set(messageErreur(e, 'Impossible de charger les statistiques.'));
          this.chargement.set(false);
        },
      });
  }
}
